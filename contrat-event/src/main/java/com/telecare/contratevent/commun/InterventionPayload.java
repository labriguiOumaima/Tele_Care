package com.telecare.contratevent.commun;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.Instant;

/**
 * Snapshot immuable de l'intervention, enrichi au fil de la saga :
 * le service beneficiaires ajoute nom et e-mail, le service utilisateurs l'assistant.
 */
public record InterventionPayload(
        Long id,
        Long alertId,
        Long beneficiaryId,
        Long assistantId,
        String nomBeneficiaire,
        String emailContact,
        @JsonFormat(shape = JsonFormat.Shape.STRING) Instant dateDemande,
        String statut) {

    public InterventionPayload avecStatut(String nouveau) {
        return new InterventionPayload(id, alertId, beneficiaryId, assistantId,
                nomBeneficiaire, emailContact, dateDemande, nouveau);
    }

    public InterventionPayload avecBeneficiaire(String nom, String email) {
        return new InterventionPayload(id, alertId, beneficiaryId, assistantId,
                nom, email, dateDemande, statut);
    }

    public InterventionPayload avecAssistant(Long assistant) {
        return new InterventionPayload(id, alertId, beneficiaryId, assistant,
                nomBeneficiaire, emailContact, dateDemande, statut);
    }
}
