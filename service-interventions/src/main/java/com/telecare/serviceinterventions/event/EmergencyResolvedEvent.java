package com.telecare.serviceinterventions.event;

import java.time.LocalDateTime;

public record EmergencyResolvedEvent(
        String eventId,
        Long interventionId,
        Long alertId,
        Long beneficiaryId,
        String compteRendu,
        @com.fasterxml.jackson.annotation.JsonFormat(shape = com.fasterxml.jackson.annotation.JsonFormat.Shape.STRING)
        LocalDateTime dateCloture
) {
}