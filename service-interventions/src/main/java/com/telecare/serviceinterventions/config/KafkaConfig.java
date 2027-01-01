package com.telecare.serviceinterventions.config;

import com.telecare.contratevent.commun.EnvelopeEvenement;
import com.telecare.contratevent.commun.Topics;
import com.telecare.serviceinterventions.exception.TransitionInterditeException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.kafka.config.TopicBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaConfig.class);

    // Topics historiques ; les 7 topics de la saga sont aussi declares pour un demarrage sans script
    @Bean
    public NewTopic alertTriggeredTopic() {
        return TopicBuilder.name("alert-triggered").partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic emergencyResolvedTopic() {
        return TopicBuilder.name("emergency-resolved").partitions(1).replicas(1).build();
    }

    @Bean
    public org.springframework.kafka.core.KafkaAdmin.NewTopics sagaTopics() {
        return new org.springframework.kafka.core.KafkaAdmin.NewTopics(java.util.stream.Stream.of(
                        Topics.CREEE, Topics.BENEFICIAIRE_VALIDE, Topics.BENEFICIAIRE_REFUSE,
                        Topics.ASSISTANT_RESERVE, Topics.ASSISTANT_REFUSE, Topics.CONFIRMEE, Topics.ANNULEE)
                .map(nom -> TopicBuilder.name(nom).partitions(3).replicas(1).build())
                .toArray(NewTopic[]::new));
    }

    @Bean
    public NewTopic alerteActualiseeTopic() {return TopicBuilder.name("alerte.actualisee").partitions(3).replicas(1).build();}

    @Bean
    public NewTopic interventionSuiviTopic() {return TopicBuilder.name("intervention.suivi").partitions(3).replicas(1).build();}

    /** 3 tentatives (1 + 2 reessais) espacees d'1 s, puis log ERROR et message suivant. */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {
        DefaultErrorHandler handler = new DefaultErrorHandler(
                (record, ex) -> log.error("Message abandonne : topic={} partition={} offset={} eventId={}",
                        record.topic(), record.partition(), record.offset(),
                        record.value() instanceof EnvelopeEvenement e ? e.eventId() : "inconnu", ex),
                new FixedBackOff(1000L, 2L));
        handler.addNotRetryableExceptions(TransitionInterditeException.class);
        return handler;
    }
}
