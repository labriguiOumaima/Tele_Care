package com.telecare.servicenotification.messaging;

import com.telecare.contratevent.commun.Topics;
import com.telecare.contratevent.intervention.InterventionConfirmeeEvent;
import com.telecare.servicenotification.service.NotificationService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class InterventionConfirmeeConsumer {

    private final NotificationService notificationService;

    public InterventionConfirmeeConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @KafkaListener(topics = Topics.CONFIRMEE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionConfirmeeEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void recevoir(InterventionConfirmeeEvent event) {
        notificationService.notifierPriseEnCharge(event);
    }
}
