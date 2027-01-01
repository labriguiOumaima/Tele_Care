package com.telecare.serviceinterventions.messaging.fiabilite;
import com.telecare.serviceinterventions.entite.evenement.OutboxEvent;
import com.telecare.serviceinterventions.repository.evenement.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.util.UUID;
import org.springframework.transaction.support.*;

@Service
public class OutboxService {
    private final OutboxEventRepository repository;
    private final ObjectMapper mapper;
    private final OutboxSender sender;
    public OutboxService(OutboxEventRepository repository,ObjectMapper mapper,OutboxSender sender) {
        this.repository=repository;this.mapper=mapper;this.sender=sender;
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public void enregistrer(String topic,String cle,UUID eventId,Object evenement) {
        try {
            OutboxEvent ligne=repository.save(new OutboxEvent(eventId,cle,topic,mapper.writeValueAsString(evenement)));
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { sender.envoyer(ligne); }
            });
        } catch(JsonProcessingException ex) {
            throw new IllegalStateException("Evenement non serialisable",ex);
        }
    }
}
