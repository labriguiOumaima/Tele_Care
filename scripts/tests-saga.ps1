# Tests du jalon V8.0 (saga choregraphiee). Prerequis : docker compose up -d, puis les services demarres.
$ErrorActionPreference = 'Stop'
$basic = @{ Authorization = 'Basic ' + [Convert]::ToBase64String([Text.Encoding]::ASCII.GetBytes('admin:admin123')) }
$run = Get-Random -Maximum 1000000

function Post($url, $body, $headers = @{}) {
    Invoke-RestMethod -Method Post -Uri $url -Headers $headers -ContentType 'application/json' -Body ($body | ConvertTo-Json)
}
function Attendre($id, $statut) {
    foreach ($n in 1..30) {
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
    ($r.Content | ConvertFrom-Json).id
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

Write-Host "Test 2 : assistant deja reserve (equivalent du stock a 0)"
$id2 = Demander ($alerte + 1) $ok.id $a.id "v8-$run-2"
$null = Attendre $id2 'ANNULEE'

Write-Host "Test 3 : beneficiaire refuse (aucun message intervention.assistant.* attendu)"
$id3 = Demander ($alerte + 2) $ko.id $a.id "v8-$run-3"
$null = Attendre $id3 'ANNULEE'

Write-Host "Test 4 : compensation (annulation puis assistant de nouveau reservable)"
$null = Invoke-RestMethod -Method Put "http://localhost:8083/interventions/$id1/annulation"
$null = Attendre $id1 'ANNULEE'
Start-Sleep -Seconds 3
$id4 = Demander ($alerte + 3) $ok.id $a.id "v8-$run-4"
$null = Attendre $id4 'AFFECTEE'
$null = Invoke-RestMethod -Method Put "http://localhost:8083/interventions/$id4/annulation"
$null = Attendre $id4 'ANNULEE'
Write-Host "Termine." -ForegroundColor Green
