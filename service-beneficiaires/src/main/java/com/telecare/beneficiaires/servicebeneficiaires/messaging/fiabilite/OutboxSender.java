package com.telecare.beneficiaires.servicebeneficiaires.messaging.fiabilite;
import com.telecare.beneficiaires.servicebeneficiaires.entity.evenement.OutboxEvent;
import org.slf4j.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
@Component
public class OutboxSender {
    private static final Logger log=LoggerFactory.getLogger(OutboxSender.class);
    private final KafkaTemplate<String,String> kafka;
    private final OutboxAck ack;
    public OutboxSender(KafkaTemplate<String,String> kafka,OutboxAck ack) {this.kafka=kafka;this.ack=ack;}
    public void envoyer(OutboxEvent ligne) {
        try {
            kafka.send(ligne.getTopic(),ligne.getClePartition(),ligne.getPayload()).whenComplete((result,erreur)->{
                if(erreur!=null) {log.warn("Outbox en attente : eventId={}",ligne.getEventId(),erreur);return;}
                try {ack.confirmer(ligne.getId());log.info("Outbox acquittee : eventId={}",ligne.getEventId());}
                catch(Exception ex) {log.error("Ack non persiste, reprise possible : eventId={}",ligne.getEventId(),ex);}
            });
        } catch(Exception ex) {log.warn("Outbox en attente : eventId={}",ligne.getEventId(),ex);}
    }
}
