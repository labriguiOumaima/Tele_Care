package com.telecare.contratevent.beneficiaire;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.InterventionPayload;
import java.util.UUID;

public record InterventionBeneficiaireRefuseEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        InterventionPayload intervention, String motif) implements EnvelopeEvenement {

    public static InterventionBeneficiaireRefuseEvent depuis(EnvelopeEvenement source, InterventionPayload intervention, String motif) {
        return new InterventionBeneficiaireRefuseEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), intervention, motif);
    }
}
