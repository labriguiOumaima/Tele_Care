package com.telecare.beneficiaires.servicebeneficiaires.messaging.fiabilite;
import com.telecare.beneficiaires.servicebeneficiaires.repository.evenement.OutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.Instant;
@Service
public class OutboxAck {
    private final OutboxEventRepository repository;
    public OutboxAck(OutboxEventRepository repository) {this.repository=repository;}
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public void confirmer(Long id) {repository.acquitter(id,Instant.now());}
}
