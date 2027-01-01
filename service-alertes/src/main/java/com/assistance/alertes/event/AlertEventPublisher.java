package com.assistance.alertes.event;
import com.assistance.alertes.dto.event.AlertTriggeredEvent;
import com.assistance.alertes.entity.Alert;
import com.assistance.alertes.messaging.fiabilite.OutboxService;
import com.assistance.alertes.repository.ProtocolRepository;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;

@Component
public class AlertEventPublisher {
    private final OutboxService outbox;
    private final ProtocolRepository protocols;
    public AlertEventPublisher(OutboxService outbox, ProtocolRepository protocols){this.outbox=outbox;this.protocols=protocols;}
    public void publishAlertTriggered(Alert a){publier("alert-triggered",a);}
    public void publishAlertUpdated(Alert a){publier("alerte.actualisee",a);}
    private void publier(String topic, Alert a){
        var event=AlertTriggeredEvent.builder().alertId(a.getId()).beneficiaryId(a.getBeneficiaryId()).type(a.getType())
            .gravite(a.getGravite()).dateDeclenchement(a.getDateDeclenchement()).timestamp(LocalDateTime.now()).build();
        event.setStatut(a.getStatut().name());
        protocols.findByTypeIgnoreCase(a.getType()).ifPresent(p->{
            event.setProtocoleEtapes(p.getEtapes());
            event.setProtocoleNiveauPriorite(p.getNiveauPriorite());
        });
        outbox.enregistrer(topic,a.getId().toString(),event.getEventId(),event);
    }
}
