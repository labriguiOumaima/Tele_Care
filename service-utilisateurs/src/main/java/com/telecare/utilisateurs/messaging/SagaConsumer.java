package com.telecare.utilisateurs.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent;
import com.telecare.contratevent.commun.Topics;
import com.telecare.utilisateurs.service.ReservationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SagaConsumer {

    private final ReservationService reservationService;
    private final ObjectMapper objectMapper;

    public SagaConsumer(ReservationService reservationService, ObjectMapper objectMapper) {
        this.reservationService = reservationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = Topics.BENEFICIAIRE_VALIDE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void beneficiaireValide(InterventionBeneficiaireValideEvent event) {
        reservationService.reserver(event);
    }

    // Compensation : sans reservation ACQUISE (refus ou rejeu), rien n'est fait
    @KafkaListener(topics = Topics.ANNULEE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionAnnuleeEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void annulee(com.telecare.contratevent.intervention.InterventionAnnuleeEvent event) {
        reservationService.liberer(event.eventId(), event.intervention().id());
    }

    // Fin normale d'une intervention : l'assistant redevient disponible
    @KafkaListener(topics = "emergency-resolved", properties = {
            "value.deserializer=org.apache.kafka.common.serialization.StringDeserializer"
    })
    public void urgenceResolue(String message) throws com.fasterxml.jackson.core.JsonProcessingException {
        var json = objectMapper.readTree(message);
        var id = json.get("interventionId");
        if (id != null && id.canConvertToLong()) {
            var eventId = json.path("eventId").asText();
            if (eventId.isBlank()) reservationService.liberer(id.asLong());
            else reservationService.liberer(java.util.UUID.fromString(eventId), id.asLong());
        }
    }
}
