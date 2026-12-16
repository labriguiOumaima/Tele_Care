package com.telecare.contratevent.intervention;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.InterventionPayload;
import java.util.UUID;

public record InterventionConfirmeeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        InterventionPayload intervention) implements EnvelopeEvenement {

    public static InterventionConfirmeeEvent depuis(EnvelopeEvenement source, InterventionPayload intervention) {
        return new InterventionConfirmeeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), intervention);
    }
}
