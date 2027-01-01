# V8.1 — Outbox et Inbox Tele-Care
Les bases H2 fichier existaient déjà, y compris notification et bénéficiaires. Les quatre producteurs
(interventions, bénéficiaires, utilisateurs et alertes) enregistrent le JSON en transaction ; l'envoi immédiat et le relais utilisent la même chaîne.
La garde UUID est persistée dans la transaction métier ; un rollback retire aussi la marque.
Les topics historiques alert-triggered et emergency-resolved empruntent également l'outbox.
Le SMTP n'est pas transactionnel : une panne entre acceptation SMTP et commit peut encore dupliquer l'e-mail.
