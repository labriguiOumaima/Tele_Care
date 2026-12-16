package com.telecare.contratevent.beneficiaire;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.InterventionPayload;
import java.util.UUID;

public record InterventionBeneficiaireValideEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        InterventionPayload intervention) implements EnvelopeEvenement {

    public static InterventionBeneficiaireValideEvent depuis(EnvelopeEvenement source, InterventionPayload intervention) {
        return new InterventionBeneficiaireValideEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), intervention);
    }
}
