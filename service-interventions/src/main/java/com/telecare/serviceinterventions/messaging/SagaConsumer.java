package com.telecare.serviceinterventions.messaging;

import com.telecare.contratevent.commun.Topics;
import com.telecare.serviceinterventions.service.SagaService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SagaConsumer {

    private final SagaService saga;

    public SagaConsumer(SagaService saga) {
        this.saga = saga;
    }

    @KafkaListener(topics = Topics.BENEFICIAIRE_VALIDE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void beneficiaireValide(com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent event) {
        saga.beneficiaireValide(event);
    }

    @KafkaListener(topics = Topics.BENEFICIAIRE_REFUSE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.beneficiaire.InterventionBeneficiaireRefuseEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void beneficiaireRefuse(com.telecare.contratevent.beneficiaire.InterventionBeneficiaireRefuseEvent event) {
        saga.beneficiaireRefuse(event);
    }

    @KafkaListener(topics = Topics.ASSISTANT_RESERVE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.assistant.InterventionAssistantReserveEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void assistantReserve(com.telecare.contratevent.assistant.InterventionAssistantReserveEvent event) {
        saga.assistantReserve(event);
    }

    @KafkaListener(topics = Topics.ASSISTANT_REFUSE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.assistant.InterventionAssistantRefuseEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void assistantRefuse(com.telecare.contratevent.assistant.InterventionAssistantRefuseEvent event) {
        saga.assistantRefuse(event);
    }

    @KafkaListener(topics = Topics.ANNULEE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionAnnuleeEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void annulee(com.telecare.contratevent.intervention.InterventionAnnuleeEvent event) {
        saga.annulee(event);
    }
}
