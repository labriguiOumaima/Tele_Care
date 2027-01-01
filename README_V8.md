# Jalon V8.0 : saga chorégraphiée dans Tele-Care

## Objectif
Créer une intervention n'appelle plus les autres services. `POST /interventions/new` enregistre l'intervention et
répond **202** (« reçu », pas « confirmé »). Les services se coordonnent ensuite **par événements Kafka**, sans
orchestrateur : chacun réagit à un fait et publie son propre résultat. Si une étape échoue, on **compense**.

## Ce qui a été réalisé (une étape du TP = un commit)
1. **Module partagé `contrat-event`** : les 7 événements en une seule définition, en Java pur (sans Spring ni JPA).
   Chaque message porte une enveloppe (`eventId`, `eventVersion`, `occurredAt`, `correlationId`, `causationId`) et un
   payload `InterventionPayload`, enrichi par copie immuable au fil du flux.
2. **7 topics Kafka** créés à la main avec `kafka-topics.sh` (3 partitions, réplication 1, auto-création désactivée).
3. **Ancien flux de notification retiré** : `service-notification` lit directement `intervention.confirmee`.
4. **Chorégraphie** : producteurs et consommateurs dans les services, 202 avec `Location`, suppression de l'appel
   synchrone de réservation.
5. **Compensation** : annuler une intervention libère l'assistant réservé.

## Correspondance avec le TP

| Dans le TP (e-commerce) | Dans Tele-Care |
|---|---|
| commandes-service | `service-interventions` |
| clients-service (valide le client) | `service-beneficiaires` (valide le bénéficiaire) |
| catalogue-service (réserve le stock) | `service-utilisateurs` (réserve l'assistant) |
| notification-service | `service-notification` |
| EN_ATTENTE_CLIENT / EN_ATTENTE_STOCK / CONFIRMEE / ANNULEE | EN_ATTENTE_BENEFICIAIRE / EN_ATTENTE_ASSISTANT / **AFFECTEE** / ANNULEE |

## Les 7 topics

| Topic | Publié par | Lu par |
|---|---|---|
| `intervention.creee` | interventions | beneficiaires |
| `intervention.beneficiaire.valide` | beneficiaires | interventions, utilisateurs |
| `intervention.beneficiaire.refuse` | beneficiaires | interventions |
| `intervention.assistant.reserve` | utilisateurs | interventions |
| `intervention.assistant.refuse` | utilisateurs | interventions |
| `intervention.confirmee` | interventions | notification, alertes |
| `intervention.annulee` | interventions | utilisateurs, interventions |

La clé Kafka est l'`id` de l'intervention : ses messages passent par la même partition, donc dans l'ordre.

## Déroulement
1. **interventions** enregistre en `EN_ATTENTE_BENEFICIAIRE`, publie `creee`, répond 202.
2. **beneficiaires** vérifie que le bénéficiaire existe et a un contact avec e-mail, puis publie `valide` ou `refuse`.
3. Refus : `ANNULEE`, fin. Valide : `EN_ATTENTE_ASSISTANT`.
4. **utilisateurs** réserve l'assistant (une seule transaction) et publie `reserve` ou `refuse`.
5. Réservé : `AFFECTEE`, `interventions` publie `confirmee`, et **notification** envoie l'e-mail.
   Refusé : `ANNULEE`, `interventions` publie `annulee`.
6. Sur `annulee`, **utilisateurs** libère l'assistant (compensation).

## Choix techniques
- **Publication après le commit** (`SagaPublisher`) : un message ne part jamais dans la transaction.
- **Mise à jour conditionnelle en SQL** (`transitionner`) : `UPDATE … WHERE id = ? AND statut IN (…)`. La base
  arbitre la concurrence ; zéro ligne modifiée = rejeu ou message tardif, on ne publie rien.
- **Idempotence** : même `Idempotency-Key` = même intervention ; unicité de la réservation par intervention ;
  libération de l'assistant seulement si la réservation est `ACQUISE`.
- **Échec d'un consommateur** : 3 tentatives espacées d'1 s, puis log ERROR et message suivant.
- **Producteur** : délais courts et idempotence activée, pour que le POST réponde vite si Kafka est arrêté.
- **Un seul mapper** (`InterventionPayloadMapper`) transforme l'entité en payload.

## Changements de comportement
- `POST /interventions/new` répond **202** ; la création n'appelle plus aucun service par Feign.
- `PUT /interventions/{id}` (changer d'assistant) est retiré ; `PUT /interventions/{id}/annulation` est ajouté (202).
- `DELETE` : uniquement sur une intervention `ANNULEE`.
- Le topic `intervention-assigned` est remplacé par `intervention.confirmee`.
