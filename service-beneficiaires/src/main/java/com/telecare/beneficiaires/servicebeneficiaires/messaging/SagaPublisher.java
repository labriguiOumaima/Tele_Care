package com.telecare.beneficiaires.servicebeneficiaires.messaging;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Publie les faits de la saga APRES le commit (cle Kafka = id de l'intervention). */
@Component
public class SagaPublisher {

    private static final Logger log = LoggerFactory.getLogger(SagaPublisher.class);

    private final KafkaTemplate<String, Object> kafka;

    public SagaPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public void publierApresCommit(String topic, Long interventionId, EnvelopeEvenement event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoyer(topic, interventionId, event);
                }
            });
        } else {
            envoyer(topic, interventionId, event);
        }
    }

    private void envoyer(String topic, Long interventionId, EnvelopeEvenement event) {
        try {
            kafka.send(topic, String.valueOf(interventionId), event).whenComplete((ok, erreur) -> {
                if (erreur != null) {
                    log.error("Evenement perdu : topic={} eventId={}", topic, event.eventId(), erreur);
                } else {
                    log.info("Publie : topic={} eventId={}", topic, event.eventId());
                }
            });
        } catch (Exception ex) {
            log.error("Evenement perdu : topic={} eventId={}", topic, event.eventId(), ex);
        }
    }
}
