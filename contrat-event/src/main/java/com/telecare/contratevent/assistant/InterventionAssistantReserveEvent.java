package com.telecare.contratevent.assistant;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.InterventionPayload;
import java.util.UUID;

public record InterventionAssistantReserveEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        InterventionPayload intervention) implements EnvelopeEvenement {

    public static InterventionAssistantReserveEvent depuis(EnvelopeEvenement source, InterventionPayload intervention) {
        return new InterventionAssistantReserveEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), intervention);
    }
}
