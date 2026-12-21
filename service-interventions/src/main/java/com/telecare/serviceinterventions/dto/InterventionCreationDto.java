package com.telecare.serviceinterventions.dto;

import jakarta.validation.constraints.NotNull;

public record InterventionCreationDto(
        @NotNull(message = "alertId est obligatoire")
        Long alertId,

        @NotNull(message = "beneficiaryId est obligatoire")
        Long beneficiaryId,

        // Facultatif : sans valeur, service-utilisateurs choisit un assistant disponible
        Long assistantId
) {
}
