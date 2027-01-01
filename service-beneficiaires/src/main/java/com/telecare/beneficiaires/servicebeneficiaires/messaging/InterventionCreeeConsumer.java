package com.telecare.beneficiaires.servicebeneficiaires.messaging;
import com.telecare.contratevent.commun.Topics;
import com.telecare.contratevent.intervention.InterventionCreeeEvent;
import com.telecare.beneficiaires.servicebeneficiaires.service.ValidationInterventionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
@Component
public class InterventionCreeeConsumer {
    private final ValidationInterventionService service;
    public InterventionCreeeConsumer(ValidationInterventionService service) {this.service=service;}
    @KafkaListener(topics = Topics.CREEE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionCreeeEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void recevoir(InterventionCreeeEvent event) {service.traiter(event);}
}
