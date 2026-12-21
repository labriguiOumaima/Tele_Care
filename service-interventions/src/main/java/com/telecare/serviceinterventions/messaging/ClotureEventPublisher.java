package com.telecare.serviceinterventions.messaging;

import com.telecare.serviceinterventions.event.EmergencyResolvedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ClotureEventPublisher {

    public static final String TOPIC_EMERGENCY_RESOLVED = "emergency-resolved";

    private static final Logger log = LoggerFactory.getLogger(ClotureEventPublisher.class);

    private final KafkaTemplate<String, Object> kafka;

    public ClotureEventPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public void publierCloture(EmergencyResolvedEvent event) {
        try {
            kafka.send(TOPIC_EMERGENCY_RESOLVED, String.valueOf(event.alertId()), event).whenComplete((ok, erreur) -> {
                if (erreur != null) {
                    log.error("Publication emergency-resolved echouee, eventId={}", event.eventId(), erreur);
                }
            });
        } catch (Exception ex) {
            log.error("Publication emergency-resolved impossible, eventId={}", event.eventId(), ex);
        }
    }
}
