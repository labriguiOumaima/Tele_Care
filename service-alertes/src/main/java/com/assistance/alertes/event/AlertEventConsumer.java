package com.assistance.alertes.event;

import com.assistance.alertes.messaging.fiabilite.InboxService;
import com.assistance.alertes.dto.event.EmergencyResolvedEvent;
import com.telecare.contratevent.intervention.InterventionConfirmeeEvent;
import com.assistance.alertes.dto.request.AlertStatusUpdateDTO;
import com.assistance.alertes.dto.response.AlertResponseDTO;
import com.assistance.alertes.entity.AlertStatus;
import com.assistance.alertes.service.AlertService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AlertEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(AlertEventConsumer.class);

    private final InboxService inbox;
    private final AlertService alertService;

    public AlertEventConsumer(AlertService alertService, InboxService inbox) {
        this.alertService = alertService;
        this.inbox = inbox;
    }

    @KafkaListener(
            topics = "intervention.confirmee",
            groupId = "alertes-group",
            autoStartup = "${spring.kafka.listener.auto-startup:true}",
            properties = {
                    "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionConfirmeeEvent",
                    "spring.json.use.type.headers=false",
                    "spring.json.trusted.packages=com.telecare.contratevent.*"
            }
    )
    @org.springframework.transaction.annotation.Transactional
    public AlertResponseDTO onInterventionConfirmee(InterventionConfirmeeEvent event) {
        if (!inbox.marquerTraite(event.eventId())) return null;
        Long alertId = event.intervention().alertId();
        log.info("[KAFKA RECU] intervention.confirmee : alertId={}, interventionId={}",
                alertId, event.intervention().id());

        AlertResponseDTO current = alertService.getAlertById(alertId);
        if (current.getStatut() == AlertStatus.RESOLUE) return current;

        AlertResponseDTO updated = alertService.updateAlertStatus(alertId,
                AlertStatusUpdateDTO.builder().statut(AlertStatus.PRISE_EN_CHARGE).build());
        log.info("[CYCLE DE VIE] Alerte id={} : {}", updated.getId(), updated.getStatut());
        return updated;
    }

    @KafkaListener(
            topics = "emergency-resolved",
            groupId = "alertes-group",
            autoStartup = "${spring.kafka.listener.auto-startup:true}",
            properties = {
                    "spring.json.value.default.type=com.assistance.alertes.dto.event.EmergencyResolvedEvent",
                    "spring.json.use.type.headers=false"
            }
    )
    @org.springframework.transaction.annotation.Transactional
    public AlertResponseDTO onEmergencyResolved(
            EmergencyResolvedEvent event) {
        if(event.getEventId()!=null && !inbox.marquerTraite(java.util.UUID.fromString(event.getEventId()))) return null;

        log.info(
                "[KAFKA RECU] emergency-resolved : alertId={}, interventionId={}",
                event.getAlertId(),
                event.getInterventionId()
        );

        AlertStatusUpdateDTO updateDTO = AlertStatusUpdateDTO.builder()
                .statut(AlertStatus.RESOLUE)
                .compteRendu(event.getCompteRendu())
                .build();

        AlertResponseDTO updated =
                alertService.updateAlertStatus(event.getAlertId(), updateDTO);

        log.info(
                "[CYCLE DE VIE] Alerte id={} : {}, compte-rendu={}",
                updated.getId(),
                updated.getStatut(),
                updated.getCompteRendu()
        );

        return updated;
    }
}