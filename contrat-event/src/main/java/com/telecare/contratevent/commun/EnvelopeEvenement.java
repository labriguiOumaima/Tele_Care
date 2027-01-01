package com.telecare.contratevent.commun;

import java.time.Instant;
import java.util.UUID;

/** Enveloppe commune aux sept evenements. */
public interface EnvelopeEvenement {
    UUID eventId();
    int eventVersion();
    String occurredAt();
    /** Le processus : l'Idempotency-Key de l'intervention. */
    String correlationId();
    /** eventId du message declencheur, null au premier. */
    UUID causationId();

    static UUID occurrence() {
        return UUID.randomUUID();
    }

    static String maintenant() {
        return Instant.now().toString();
    }
}
