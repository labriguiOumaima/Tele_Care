# Tests du jalon V8.0 (saga choregraphiee). Prerequis : docker compose -p $ProjetDocker up -d, puis les services demarres.
param([switch]$PerteKafka, [switch]$PausePreuves, [string]$ProjetDocker = 'telecare-validation')   # -PerteKafka : ajoute le test T4 (arrete puis redemarre Kafka)
$ErrorActionPreference = 'Stop'
Set-Location (Split-Path $PSScriptRoot -Parent)   # docker compose -p $ProjetDocker et reports/ depuis la racine
New-Item -ItemType Directory -Force reports | Out-Null
Start-Transcript -Path 'reports/preuves-v81-v82.log' -Force | Out-Null
$basic = @{ Authorization = 'Basic ' + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('admin:admin123')) }
$run = Get-Random -Maximum 1000000

function Post($url, $body, $headers = @{}) {
    Invoke-RestMethod -Method Post -Uri $url -Headers $headers -ContentType 'application/json' -Body ($body | ConvertTo-Json)
}
function Attendre($id, $statut) {
    foreach ($n in 1..120) {
        $i = Invoke-RestMethod "http://localhost:8083/interventions/$id"
        if ($i.statut -eq $statut) { Write-Host "  OK : intervention $id -> $statut" -ForegroundColor Green; return $i }
        Start-Sleep -Seconds 1
    }
    throw "Intervention $id : attendu $statut, obtenu $($i.statut)"
}
function Demander($alerte, $benef, $assistant, $cle) {
    $r = Invoke-WebRequest -UseBasicParsing -Method Post -Uri 'http://localhost:8083/interventions/new' `
        -Headers @{ 'Idempotency-Key' = $cle } -ContentType 'application/json' `
        -Body (@{ alertId = $alerte; beneficiaryId = $benef; assistantId = $assistant } | ConvertTo-Json)
    Write-Host "  HTTP $($r.StatusCode) Location=$($r.Headers['Location'])"
    if ($r.StatusCode -ne 202 -or -not $r.Headers["Location"]) { throw "POST doit retourner 202 et Location" }
    ($r.Content | ConvertFrom-Json).id
}

function NbMails($adresse, $attendu) {
    foreach ($n in 1..120) {
        $m = Invoke-WebRequest -UseBasicParsing 'http://localhost:8025/api/v1/messages'
        $nb = [regex]::Matches($m.Content, '"Address"\s*:\s*"' + [regex]::Escape($adresse) + '"').Count
        if ($nb -ge $attendu) { break }
        Start-Sleep -Seconds 1
    }
    Start-Sleep -Seconds 2
    $m = Invoke-WebRequest -UseBasicParsing 'http://localhost:8025/api/v1/messages'
    $nb = [regex]::Matches($m.Content, '"Address"\s*:\s*"' + [regex]::Escape($adresse) + '"').Count
    if ($nb -ne $attendu) { throw "E-mails pour $adresse : attendu $attendu, obtenu $nb" }
    Write-Host "  OK : $nb e-mail(s) pour $adresse" -ForegroundColor Green
}
function LireTopic($topic) {
    docker compose -p $ProjetDocker exec -T kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic $topic --from-beginning --timeout-ms 8000
}

Write-Host "Preparation des donnees"
$a = Post 'http://localhost:8084/api/utilisateurs' @{ nom = "Assistant $run"; email = "a$run@test.local"; role = 'ASSISTANT' } $basic
$ok = Post 'http://localhost:8081/beneficiaires' @{ nom = "Valide $run"; age = 80; adresse = 'Casablanca'; pathologie = 'Test'; telephone = '0600000000' }
$null = Post 'http://localhost:8081/contacts' @{ beneficiaryId = $ok.id; nom = 'Famille'; lien = 'Fille'; telephone = '0600000001'; email = "famille$run@test.local" }
$ko = Post 'http://localhost:8081/beneficiaires' @{ nom = "Sans contact $run"; age = 80; adresse = 'Casablanca'; pathologie = 'Test'; telephone = '0600000000' }
# Identifiants d'alerte fictifs : la creation n'appelle plus service-alertes
$alerte = 100000 + $run

Write-Host "Test 1 : nominal (202 puis AFFECTEE + e-mail sur http://localhost:8025)"
$id1 = Demander $alerte $ok.id $a.id "v8-$run-1"
$null = Attendre $id1 'AFFECTEE'
NbMails "famille$run@test.local" 1

Write-Host "Test 2 : assistant deja reserve (equivalent du stock a 0)"
$id2 = Demander ($alerte + 1) $ok.id $a.id "v8-$run-2"
$null = Attendre $id2 'ANNULEE'

Write-Host "Test 3 : beneficiaire refuse (aucun message intervention.assistant.* attendu)"
$id3 = Demander ($alerte + 2) $ko.id $a.id "v8-$run-3"
$null = Attendre $id3 'ANNULEE'
foreach ($t in 'intervention.assistant.reserve', 'intervention.assistant.refuse') {
    if (LireTopic $t | Select-String -SimpleMatch "v8-$run-3") { throw "Test 3 : message inattendu sur $t" }
}
Write-Host "  OK : aucun message intervention.assistant.* pour le test 3" -ForegroundColor Green
NbMails "famille$run@test.local" 1   # les refus des tests 2 et 3 n'envoient rien

Write-Host "T1 : rejeu de intervention.beneficiaire.valide"
$msg = LireTopic 'intervention.beneficiaire.valide' | Select-String -SimpleMatch "`"v8-$run-1`"" | Select-Object -First 1
if (-not $msg) { throw "T1 : message d'origine introuvable" }
"$id1|$($msg.Line)" | docker compose -p $ProjetDocker exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic intervention.beneficiaire.valide --property parse.key=true --property "key.separator=|"
Start-Sleep -Seconds 5
$null = Attendre $id1 'AFFECTEE'
NbMails "famille$run@test.local" 1
Write-Host "  Verifier la trace Evenement deja traite dans service-utilisateurs et service-interventions"

Write-Host "T-inbox : rejeu exact de la confirmation"
$confirmation = LireTopic 'intervention.confirmee' | Select-String -SimpleMatch "`"v8-$run-1`"" | Select-Object -First 1
if (-not $confirmation) { throw "T-inbox : confirmation introuvable" }
"$id1|$($confirmation.Line)" | docker compose -p $ProjetDocker exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic intervention.confirmee --property parse.key=true --property "key.separator=|"
Start-Sleep -Seconds 5
NbMails "famille$run@test.local" 1
Write-Host "EventId a verifier dans processed_event : $(($confirmation.Line | ConvertFrom-Json).eventId)"
Write-Host "CQRS : details enrichis et rejeu tardif"
$detail = Invoke-RestMethod "http://localhost:8083/interventions/$id1/detail"
if (-not $detail.nomBeneficiaire -or -not $detail.nomAssistant -or -not $detail.emailContact) { throw "Vue non enrichie" }
$late = $msg.Line | ConvertFrom-Json
$late.eventId = [guid]::NewGuid().ToString()
"$id1|$($late | ConvertTo-Json -Depth 10 -Compress)" | docker compose -p $ProjetDocker exec -T kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 --topic intervention.beneficiaire.valide --property parse.key=true --property "key.separator=|"
Start-Sleep -Seconds 5
$null = Attendre $id1 'AFFECTEE'
NbMails "famille$run@test.local" 1
Write-Host "Test 4 : compensation (annulation puis assistant de nouveau reservable)"
$null = Invoke-RestMethod -Method Put "http://localhost:8083/interventions/$id1/annulation"
$null = Attendre $id1 'ANNULEE'
Start-Sleep -Seconds 3
$id4 = Demander ($alerte + 3) $ok.id $a.id "v8-$run-4"
$null = Attendre $id4 'AFFECTEE'
$null = Invoke-RestMethod -Method Put "http://localhost:8083/interventions/$id4/annulation"
$null = Attendre $id4 'ANNULEE'
if ($PerteKafka) {
    Write-Host "T4 : Kafka arrete (202 attendu, evenement conserve dans outbox)"
    docker compose -p $ProjetDocker stop kafka
    try {
        $id5 = Demander ($alerte + 4) $ok.id $a.id "v8-$run-5"
        Start-Sleep -Seconds 10
        $null = Attendre $id5 'EN_ATTENTE_BENEFICIAIRE'
        Write-Host "  SQL H2 : SELECT * FROM OUTBOX_EVENT WHERE STATUT=0 ; evenement en attente."
        if ($PausePreuves) { Read-Host "Capturer la ligne 0 en H2 puis Entree pour redemarrer Kafka" }
    } finally {
        docker compose -p $ProjetDocker start kafka
    }
    $null = Attendre $id5 'AFFECTEE'
    NbMails "famille$run@test.local" 3
    Write-Host "  OK : reprise apres panne sans nouvelle requete POST" -ForegroundColor Green
}
Write-Host "Termine. Preuves : reports/preuves-v81-v82.log" -ForegroundColor Green
Stop-Transcript | Out-Null



