package com.telecare.contratevent.assistant;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.InterventionPayload;
import java.util.UUID;

public record InterventionAssistantRefuseEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        InterventionPayload intervention, String motif) implements EnvelopeEvenement {

    public static InterventionAssistantRefuseEvent depuis(EnvelopeEvenement source, InterventionPayload intervention, String motif) {
        return new InterventionAssistantRefuseEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), intervention, motif);
    }
}
