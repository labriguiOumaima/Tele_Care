package com.telecare.serviceinterventions.messaging;
import com.telecare.serviceinterventions.event.EmergencyResolvedEvent;
import com.telecare.serviceinterventions.messaging.fiabilite.OutboxService;
import org.springframework.stereotype.Component;
import java.util.UUID;
@Component
public class ClotureEventPublisher {
    public static final String TOPIC_EMERGENCY_RESOLVED="emergency-resolved";
    private final OutboxService outbox;
    public ClotureEventPublisher(OutboxService outbox) {this.outbox=outbox;}
    public void publierCloture(EmergencyResolvedEvent event) {
        outbox.enregistrer(TOPIC_EMERGENCY_RESOLVED,String.valueOf(event.alertId()),UUID.fromString(event.eventId()),event);
    }
}
