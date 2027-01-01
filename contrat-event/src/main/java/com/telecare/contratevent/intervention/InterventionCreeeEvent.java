package com.telecare.contratevent.intervention;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.InterventionPayload;
import java.util.UUID;

public record InterventionCreeeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        InterventionPayload intervention) implements EnvelopeEvenement {

    public static InterventionCreeeEvent creer(String correlationId, InterventionPayload intervention) {
        return new InterventionCreeeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, null, intervention);
    }
}
