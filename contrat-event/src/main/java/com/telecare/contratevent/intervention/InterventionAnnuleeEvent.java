package com.telecare.contratevent.intervention;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.InterventionPayload;
import java.util.UUID;

public record InterventionAnnuleeEvent(
        UUID eventId, int eventVersion, String occurredAt,
        String correlationId, UUID causationId,
        InterventionPayload intervention, String motif) implements EnvelopeEvenement {

    public static InterventionAnnuleeEvent depuis(EnvelopeEvenement source, InterventionPayload intervention, String motif) {
        return new InterventionAnnuleeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                source.correlationId(), source.eventId(), intervention, motif);
    }

    /** Annulation demandee par l'utilisateur : aucun message declencheur. */
    public static InterventionAnnuleeEvent demandee(String correlationId, InterventionPayload intervention, String motif) {
        return new InterventionAnnuleeEvent(EnvelopeEvenement.occurrence(), 1, EnvelopeEvenement.maintenant(),
                correlationId, null, intervention, motif);
    }
}
