package com.assistance.alertes.event;
import com.assistance.alertes.dto.event.AlertTriggeredEvent;
import com.assistance.alertes.entity.Alert;
import com.assistance.alertes.messaging.fiabilite.OutboxService;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
@Component
public class AlertEventPublisher {
    private final OutboxService outbox;
    public AlertEventPublisher(OutboxService outbox){this.outbox=outbox;}
    public void publishAlertTriggered(Alert a){
        var event=AlertTriggeredEvent.builder().alertId(a.getId()).beneficiaryId(a.getBeneficiaryId()).type(a.getType()).gravite(a.getGravite()).dateDeclenchement(a.getDateDeclenchement()).timestamp(LocalDateTime.now()).build();
        outbox.enregistrer("alert-triggered",a.getId().toString(),event.getEventId(),event);
    }
}
