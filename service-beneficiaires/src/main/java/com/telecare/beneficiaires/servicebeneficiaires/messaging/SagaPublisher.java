package com.telecare.beneficiaires.servicebeneficiaires.messaging;
import com.telecare.beneficiaires.servicebeneficiaires.messaging.fiabilite.OutboxService;
import com.telecare.contratevent.commun.EnvelopeEvenement;
import org.springframework.stereotype.Component;
@Component
public class SagaPublisher {
    private final OutboxService outbox;
    public SagaPublisher(OutboxService outbox) {this.outbox=outbox;}
    public void publierApresCommit(String topic,Long interventionId,EnvelopeEvenement event) {
        outbox.enregistrer(topic,String.valueOf(interventionId),event.eventId(),event);
    }
}
