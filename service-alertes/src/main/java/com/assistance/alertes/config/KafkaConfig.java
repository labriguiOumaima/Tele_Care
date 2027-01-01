package com.assistance.alertes.config;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.assistance.alertes.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConfig.class);

    /** 3 tentatives (1 + 2 reessais) espacees d'1 s, puis log ERROR et message suivant. */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                (record, ex) -> log.error("Message abandonne : topic={} partition={} offset={} eventId={}",
                        record.topic(), record.partition(), record.offset(),
                        record.value() instanceof EnvelopeEvenement e ? e.eventId() : "inconnu", ex),
                new FixedBackOff(1000L, 2L));
        handler.addNotRetryableExceptions(ResourceNotFoundException.class);
        return handler;
    }
}
