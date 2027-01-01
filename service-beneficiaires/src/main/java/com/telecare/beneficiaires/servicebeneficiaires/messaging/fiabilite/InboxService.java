package com.telecare.beneficiaires.servicebeneficiaires.messaging.fiabilite;
import com.telecare.beneficiaires.servicebeneficiaires.entity.evenement.ProcessedEvent;
import com.telecare.beneficiaires.servicebeneficiaires.repository.evenement.ProcessedEventRepository;
import jakarta.persistence.EntityManager;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.util.UUID;
@Service
public class InboxService {
    private static final Logger log=LoggerFactory.getLogger(InboxService.class);
    private final ProcessedEventRepository repository;
    private final EntityManager em;
    public InboxService(ProcessedEventRepository repository,EntityManager em) {this.repository=repository;this.em=em;}
    @Transactional(propagation=Propagation.MANDATORY)
    public boolean marquerTraite(UUID eventId) {
        if(repository.existsById(eventId)) {log.info("Evenement deja traite : {}",eventId);return false;}
        em.persist(new ProcessedEvent(eventId));
        em.flush(); // contrainte d'unicite avant l'effet ; rollback commun
        return true;
    }
}
