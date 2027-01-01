package com.telecare.serviceinterventions.lecture;

import com.telecare.contratevent.commun.Topics;
import static com.telecare.serviceinterventions.entite.StatutIntervention.*;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ProjectionConsumer {

    private final ProjectionService projection;

    public ProjectionConsumer(ProjectionService projection) {
        this.projection = projection;
    }

    @KafkaListener(groupId = "interventions-projection", topics = Topics.BENEFICIAIRE_VALIDE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void beneficiaireValide(com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent event) {
        projection.projeter(event.intervention(), EN_ATTENTE_ASSISTANT, null);
    }

    @KafkaListener(groupId = "interventions-projection", topics = Topics.BENEFICIAIRE_REFUSE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.beneficiaire.InterventionBeneficiaireRefuseEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void beneficiaireRefuse(com.telecare.contratevent.beneficiaire.InterventionBeneficiaireRefuseEvent event) {
        projection.projeter(event.intervention(), ANNULEE, event.motif());
    }

    @KafkaListener(groupId = "interventions-projection", topics = Topics.ASSISTANT_RESERVE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.assistant.InterventionAssistantReserveEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void assistantReserve(com.telecare.contratevent.assistant.InterventionAssistantReserveEvent event) {
        projection.projeter(event.intervention(), AFFECTEE, null);
    }

    @KafkaListener(groupId = "interventions-projection", topics = Topics.ASSISTANT_REFUSE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.assistant.InterventionAssistantRefuseEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void assistantRefuse(com.telecare.contratevent.assistant.InterventionAssistantRefuseEvent event) {
        projection.projeter(event.intervention(), ANNULEE, event.motif());
    }

    @KafkaListener(groupId = "interventions-projection", topics = Topics.ANNULEE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionAnnuleeEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void annulee(com.telecare.contratevent.intervention.InterventionAnnuleeEvent event) {
        projection.projeter(event.intervention(), ANNULEE, event.motif(), true);
    }
    @KafkaListener(groupId="interventions-projection", topics="intervention.suivi", properties={
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionSuiviEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"})
    public void suivi(com.telecare.contratevent.intervention.InterventionSuiviEvent event){projection.suivi(event);}
}
