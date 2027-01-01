# Tele-Care — V8.1 Outbox/Inbox + V8.2 CQRS

## 1. Démarrage Windows (copie séparée)

Ne supprime pas ton dépôt initial. Décompresse le ZIP dans E:\\Tele_Care_V81_V82. Ouvre PowerShell dans le dossier qui contient `pom.xml`. Il faut Java 17+, Python 3.10+, Docker Desktop démarré et accès Maven Central. Arrête d'abord tes anciennes instances Tele-Care qui occupent les ports.

```powershell
cd E:\Tele_Care_V81_V82
python scripts/telecare.py start
```

Le script compile tous les modules et exécute les tests Maven, démarre Kafka/Mailpit dans le projet Compose telecare-validation, lance Config Server, Eureka, les cinq services et Gateway. Les logs sont dans .runtime. Les topics sont déclarés automatiquement par les beans KafkaAdmin.

Pour lancer les scénarios de saga, rejouabilité, reprise Kafka, avec des données de test nouvelles :

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\tests-v81-v82.ps1 -PerteKafka -PausePreuves
```

Ce script arrête puis relance uniquement Kafka du projet Compose de test. Le compte admin:admin123 est celui de la configuration locale fournie. Les preuves réelles sont produites dans reports/preuves-v81-v82.log. Le test autonome complet de la lecture fait partie du runner suivant : arrêter d'abord les services du premier lancement.

```powershell
python scripts/telecare.py stop
.\Verifier-TeleCare.ps1 -KeepRunning
```

Le runner lance les tests des versions précédentes, le cycle alerte/intervention, puis l'arrêt temporaire des services voisins et les trois GET locaux. Il produit reports/test-results.json, une collection Postman de résultats observés et .runtime/*.log. S'il signale une erreur, consulter ces fichiers et ne pas considérer le test validé.

## 2. Preuves SQL et captures à rendre (TP §9 V8.1 / §7 V8.2)

Ouvrir http://localhost:8083/h2-console (interventions). Avec le runner, JDBC URL = jdbc:h2:file:E:/Tele_Care_V81_V82/.runtime/data/service-interventions ; si les services sont lancés manuellement depuis leur dossier, utiliser la valeur de spring.datasource.url du config-repo. Utiliser le login H2 (sa, mot de passe vide dans la configuration de démonstration, vérifier les propriétés si modifiées). Les autres consoles sont accessibles sur 8081 (bénéficiaires), 8084 (utilisateurs), 8082 (alertes), 8085 (notification), avec le nom de service correspondant dans le chemin JDBC. Utiliser le chemin absolu de TON dossier.

```sql
SELECT ID, EVENT_ID, TOPIC, STATUT, CREE_LE, ENVOYE_LE FROM OUTBOX_EVENT ORDER BY ID DESC;
SELECT * FROM PROCESSED_EVENT ORDER BY TRAITE_LE DESC;
SELECT * FROM INTERVENTION_VUE ORDER BY ID DESC;
SELECT * FROM ALERTE_VUE ORDER BY ID DESC;
```

- Nominal : HTTP 202 avec Location, AFFECTEE et détail enrichi, e-mail unique dans http://localhost:8025 ; outbox en 1.
- Refus bénéficiaire : ANNULEE et motif ; aucun fait assistant pour cette corrélation (Kafka UI http://localhost:8090).
- Refus assistant : ANNULEE et motif ; vérifier la réservation du premier parcours dans la base utilisateurs.
- T-inbox : script rejoue la confirmation avec le même eventId ; capturer le log « Evenement deja traite » et le résultat du COUNT(*) dans notification (UUID affiché par le script).
- T-reprise : à la pause, capturer la ligne outbox en 0 puis relancer Kafka et attendre jusqu'à 120 s ; capturer la même ligne devenue 1, l'intervention AFFECTEE et un seul e-mail de ce parcours.
- Compensation : annulation de l'intervention affectée puis réutilisation du même assistant ; vérifier la réservation libérée.
- Ordre : republier bénéficiaire.valide avec un nouvel UUID ; le statut de la vue reste AFFECTEE.
- Autonomie : runner complet avec services voisins arrêtés durant le test ; 200 sur les trois GET et détail intact. Vérifier aussi via Gateway http://localhost:8080/service-interventions/interventions/{id}/detail en remplaçant id par celui du test.

## 3. Reconstruction (test 6 V8.2, uniquement sur la base de démonstration)

Faire une sauvegarde de .runtime/data après arrêt des applications. Ne pas effectuer ce test sur la base de production ni supprimer les tables d'écriture. Arrêter les services avec `python scripts/telecare.py stop`. Le groupe de projection doit être inactif. Lancer le shell H2 depuis le dossier racine :

```powershell
$h2 = Get-ChildItem "$env:USERPROFILE\.m2\repository\com\h2database\h2" -Recurse -Filter "h2-*.jar" | Where-Object { $_.Name -notmatch 'sources|javadoc' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
$db = ((Resolve-Path .runtime/data).Path -replace '\\','/') + '/service-interventions'
java -cp $h2.FullName org.h2.tools.Shell -url "jdbc:h2:file:$db" -user sa -password "" -sql "DELETE FROM INTERVENTION_VUE; DELETE FROM ALERTE_VUE;"
docker compose -p telecare-validation exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group interventions-projection --reset-offsets --to-earliest --all-topics --execute
docker compose -p telecare-validation exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --group interventions-projection-alertes --reset-offsets --to-earliest --all-topics --execute
python scripts/telecare.py start --skip-build
```

Appeler GET /interventions/{id}/detail pour une intervention précédemment confirmée, et vérifier les tables de vue reconstituées. Une intervention qui n'avait reçu aucun fait reste absente. Ne réinitialiser jamais le groupe service-interventions (écriture). La rétention Kafka de la configuration locale est de 7 jours.

## 4. Git

Le RAR fourni était une copie de worktree et son fichier .git pointait vers E:\\Tele_Care-groupe (historique inaccessible). La livraison contient un bundle Git indépendant : un commit de base importée, 6 étapes V8.1, 7 étapes V8.2 et un commit de validation. Voir livraison/. Pour retrouver les commits dans une nouvelle copie, depuis le dossier extrait :

```powershell
git clone .\livraison\TeleCare-V81-V82.bundle E:\Tele_Care_V81_V82-git
cd E:\Tele_Care_V81_V82-git
git log --oneline
```

N'effectue pas de push sur main ni de fusion automatique depuis cet historique indépendant. Les patches sont également disponibles dans livraison/V81-V82.patch pour intégration dans une branche de travail existante (appliquer seulement sur une base V8.0 compatible). Aucun push Github n'a été effectué.

## 4. État de validation

Tests validés :
- Compilation et tests Maven.
- Parcours nominal et refus métier.
- Idempotence et Inbox.
- Compensation.
- Reprise automatique après une panne Kafka.
- Enrichissement des vues CQRS.
- Protection contre les événements tardifs.

Tests restant à finaliser :
- Lecture autonome CQRS.
- Reconstruction des vues par rejeu Kafka.

Les jalons V7, V8.0, V8.1 et V8.2 sont intégrés
dans la branche main avec leurs tags Git.
