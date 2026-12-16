# Jalon V8.0 : saga chorégraphiée appliquée à Tele-Care

## Correspondance avec le TP

| TP (e-commerce) | Tele-Care |
|---|---|
| commandes-service | service-interventions |
| clients-service | service-beneficiaires |
| catalogue-service (stock) | service-utilisateurs (disponibilité de l'assistant) |
| notification-service | service-notification |
| EN_ATTENTE_CLIENT / EN_ATTENTE_STOCK / CONFIRMEE / ANNULEE | EN_ATTENTE_BENEFICIAIRE / EN_ATTENTE_ASSISTANT / AFFECTEE / ANNULEE |
| commande.cree | intervention.creee |
| commande.client.validee / refusee | intervention.beneficiaire.valide / refuse |
| commande.produit.reservee / refusee | intervention.assistant.reserve / refuse |
| commande.confirmee / annulee | intervention.confirmee / annulee |

Règle de validation : le bénéficiaire existe et possède au moins un contact avec e-mail.
Règle de réservation : assistant actif, rôle ASSISTANT, pas déjà réservé (une intervention à la fois).
L'assistant est libéré par annulation ou par clôture de l'intervention.

## Changements de comportement
- `POST /interventions/new` répond **202** ; le corps demande `alertId`, `beneficiaryId`, et `assistantId` (facultatif).
- La création n'appelle plus aucun service par Feign : l'existence de l'alerte n'est donc plus vérifiée.
- `PUT /interventions/{id}` (changer d'assistant) est retiré : annuler puis recréer.
- `PUT /interventions/{id}/annulation` ajouté (202), sur une intervention AFFECTEE.
- `DELETE` : uniquement sur une intervention ANNULEE.
- Le topic `intervention-assigned` est remplacé par `intervention.confirmee`.
- Après annulation, l'alerte reste PRISE_EN_CHARGE dans service-alertes (non compensé).

## Lancer
1. **Supprimer les anciennes bases H2** (dossier `service-interventions/data/`, déjà absent du zip) : l’ancien schéma refuse les nouveaux statuts.
2. `docker compose up -d` puis `powershell -ExecutionPolicy Bypass -File scripts\creer-topics.ps1`
3. À la racine : `mvn clean install` (ou dans IntelliJ, recharger le `pom.xml` racine pour voir `contrat-event`).
4. Démarrer config-server (il lit maintenant le `config-repo` local par défaut), puis eureka et les services.
5. `powershell -ExecutionPolicy Bypass -File scripts\tests-saga.ps1` (ajouter `-PerteKafka` pour T4). Sortie enregistrée dans `reports/preuves-v8.log`.

## Preuves complémentaires
- **T1 rejeu** (fait par le script) : montrer en plus, dans la console H2 ou le log de service-utilisateurs, qu'il n'y a qu'une ligne dans `reservation_assistant`.
- **T3 reprise** : arrêter service-notification, demander une intervention (AFFECTEE), redémarrer : l'e-mail part.
- **T4 perte** : `docker compose stop kafka`, puis POST. Attendu : 202, log ERROR « Evenement perdu », intervention bloquée en EN_ATTENTE_BENEFICIAIRE (corrigé par l'outbox du V8.1).

## Limite connue
Après un refus « assistant indisponible », rien n'est écrit (règle du TP). Rejouer à la main ce même `beneficiaire.valide` une fois l'assistant libre le réserverait pour une intervention déjà ANNULEE.

## Anciens fichiers devenus obsolètes
`scripts/telecare.py`, `Verifier-TeleCare.ps1`, les collections Postman et le dossier `reports/` décrivent
l'ancien comportement (201, `intervention-assigned`). Ils n'ont pas été mis à jour.
