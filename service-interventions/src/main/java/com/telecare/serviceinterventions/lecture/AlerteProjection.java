package com.telecare.serviceinterventions.lecture;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Component
public class AlerteProjection {
    private final AlerteVueRepository vues;
    private final ObjectMapper mapper;
    public AlerteProjection(AlerteVueRepository vues,ObjectMapper mapper){this.vues=vues;this.mapper=mapper;}
    @KafkaListener(groupId="interventions-projection-alertes",topics={"alert-triggered","alerte.actualisee"},
            properties="value.deserializer=org.apache.kafka.common.serialization.StringDeserializer")
    @Transactional
    public void recevoir(String json) throws com.fasterxml.jackson.core.JsonProcessingException {
        var e=mapper.readValue(json,Snapshot.class);
        if(e.alertId()==null) throw new IllegalArgumentException("alertId absent");
        AlerteVue vue=vues.findById(e.alertId()).orElseGet(()->new AlerteVue(e.alertId()));
        vue.actualiser(e.type(),e.gravite(),e.statut()==null?"DECLENCHEE":e.statut(),e.protocoleEtapes(),e.protocoleNiveauPriorite(),e.timestamp());
        vues.save(vue);
    }
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown=true)
    public record Snapshot(Long alertId,String type,String gravite,String statut,String protocoleEtapes,
                           Integer protocoleNiveauPriorite,LocalDateTime timestamp){}
}
