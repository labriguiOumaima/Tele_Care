package com.telecare.serviceinterventions.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.telecare.serviceinterventions.entite.Intervention;
import com.telecare.serviceinterventions.event.AlertTriggeredEvent;
import com.telecare.serviceinterventions.exception.InterventionExistanteException;
import com.telecare.serviceinterventions.service.InterventionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AlertTriggeredConsumer {

    public static final String TOPIC_ALERT_TRIGGERED = "alert-triggered";

    private static final Logger log = LoggerFactory.getLogger(AlertTriggeredConsumer.class);

    private final ObjectMapper objectMapper;
    private final InterventionService interventionService;

    public AlertTriggeredConsumer(ObjectMapper objectMapper, InterventionService interventionService) {
        this.objectMapper = objectMapper;
        this.interventionService = interventionService;
    }

    @KafkaListener(topics = TOPIC_ALERT_TRIGGERED)
    public void recevoir(String message) {
        // 1. Lire le message JSON (un message illisible est ignore : le reessayer ne changerait rien)
        AlertTriggeredEvent event;
        try {
            event = objectMapper.readValue(message, AlertTriggeredEvent.class);
        } catch (JsonProcessingException ex) {
            log.error("Message alert-triggered illisible, ignore : {}", message, ex);
            return;
        }

        // 2. Une saga a besoin de l'alerte et du beneficiaire
        if (event.alertId() == null || event.beneficiaryId() == null) {
            log.error("Message alert-triggered incomplet, ignore : {}", message);
            return;
        }

        // 3. Demande d'intervention : l'assistant sera choisi par service-utilisateurs
        Intervention intervention = new Intervention();
        intervention.setAlertId(event.alertId());
        intervention.setBeneficiaryId(event.beneficiaryId());

        try {
            interventionService.creerIntervention(intervention, "alert-" + event.alertId());
            log.info("Intervention demandee pour l'alerte {}", event.alertId());
        } catch (InterventionExistanteException ex) {
            log.info("Alerte {} deja traitee, message ignore", event.alertId());
        }
    }
}
