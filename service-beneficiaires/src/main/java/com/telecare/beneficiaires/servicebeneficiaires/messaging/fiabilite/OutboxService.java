package com.telecare.beneficiaires.servicebeneficiaires.messaging.fiabilite;
import com.telecare.beneficiaires.servicebeneficiaires.entity.evenement.OutboxEvent;
import com.telecare.beneficiaires.servicebeneficiaires.repository.evenement.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.util.UUID;

@Service
public class OutboxService {
    private final OutboxEventRepository repository;
    private final ObjectMapper mapper;
    public OutboxService(OutboxEventRepository repository,ObjectMapper mapper) {
        this.repository=repository;this.mapper=mapper;
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void enregistrer(String topic,String cle,UUID eventId,Object evenement) {
        try {
            repository.save(new OutboxEvent(eventId,cle,topic,mapper.writeValueAsString(evenement)));
        } catch(JsonProcessingException ex) {
            throw new IllegalStateException("Evenement non serialisable",ex);
        }
    }
}
