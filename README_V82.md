# V8.2 — CQRS Tele-Care

Le modèle métier reste dans les entités Intervention et leurs repositories. Il n'existe pas de lignes de commande chez Tele-Care : la lecture compose plutôt les interventions, les bénéficiaires, les assistants et les alertes avec leurs protocoles. Les tables de projection sont donc `intervention_vue` et `alerte_vue` dans la base H2 de service-interventions, pas dans une base partagée entre services.

| Service | Décision |
|---|---|
| interventions | CQRS : trois GET locaux, données enrichies par événements, séparation logique lecture/écriture |
| bénéficiaires | Pas de CQRS : consulte principalement ses propres données |
| utilisateurs | Pas de CQRS : consulte ses utilisateurs et réservations |
| alertes | Pas de CQRS ajouté : reste propriétaire des alertes et protocoles et publie des snapshots |
| notification | Pas de CQRS : consulte son historique local |

Un BFF adapte et agrège des réponses pour une interface cliente ; il ne sépare pas nécessairement les modèles de lecture et d'écriture. Ici le modèle local matérialisé supprime le chemin Feign de service-interventions. La Gateway conserve uniquement son rôle de routage.

Les sept faits de la saga V8.0 restent inchangés ; deux topics supplémentaires hors saga (`alerte.actualisee`, `intervention.suivi`) préservent le cycle de vie existant (arrivée, compte-rendu, clôture et suppression). Les événements historiques sont aussi conservés. Le nom et l'e-mail de l'assistant sont des champs optionnels compatibles avec le contrat V8.0. L'état initial de la vue est créé dans la transaction du POST, puis le groupe `interventions-projection` la met à jour. Le groupe `interventions-projection-alertes` alimente le snapshot des alertes. Le POST répond avec le modèle d'écriture, HTTP 202 et Location. Aucun GET n'a de repli sur Feign ou les tables d'écriture.

Cohérence à terme : un GET peut temporairement afficher un ancien statut ; les snapshots ne sont pas des données temps réel. Les événements plus anciens ne font pas régresser le statut (l'annulation explicite est autorisée depuis AFFECTEE). Une intervention refusée avant validation peut n'afficher que les identifiants. Les anciennes données V8.0 peuvent ne pas contenir les nouveaux champs enrichis. Une vue créée sans fait ultérieur ne revient pas par rejeu après vidage ; les autres reviennent si l'historique Kafka est encore disponible. Les tables outbox et inbox ne sont pas purgées automatiquement, afin de conserver les preuves ; en production définir une politique de rétention et d'archivage cohérente avec la durée maximale de rejeu.
