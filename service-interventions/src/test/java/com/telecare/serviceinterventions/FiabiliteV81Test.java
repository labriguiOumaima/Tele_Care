package com.telecare.serviceinterventions;

import com.telecare.serviceinterventions.messaging.fiabilite.*;
import com.telecare.serviceinterventions.repository.evenement.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.UUID;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.Instant;

@ActiveProfiles("test")
@SpringBootTest(properties={"spring.cloud.config.enabled=false","spring.config.import=",
        "spring.kafka.listener.auto-startup=false","app.outbox.periode-ms=3600000","app.outbox.age-minimal-ms=3600000"})
class FiabiliteV81Test {
    @Autowired OutboxService outbox;
    @Autowired OutboxEventRepository outboxRepo;
    @Autowired ProcessedEventRepository inboxRepo;
    @Autowired InboxService inbox;
    @Autowired OutboxAck ack;
    @Autowired TransactionTemplate tx;
    @MockitoBean OutboxSender sender;

    @Test void rollbackAnnuleEvenementEtMarque() {
        UUID id=UUID.randomUUID();
        assertThrows(IllegalStateException.class,()->tx.executeWithoutResult(s->{
            assertTrue(inbox.marquerTraite(id));
            outbox.enregistrer("intervention.creee","1",id,Map.of("eventId",id));
            throw new IllegalStateException("rollback volontaire");
        }));
        assertFalse(inboxRepo.existsById(id));
        assertTrue(outboxRepo.findTop100ByStatutAndCreeLeBeforeOrderByIdAsc(0,Instant.now().plusSeconds(1))
                .stream().noneMatch(row->id.equals(row.getEventId())));
        verify(sender,never()).envoyer(argThat(row->id.equals(row.getEventId())));
    }

    @Test void commitPuisAckEtRejeu() {
        UUID id=UUID.randomUUID();
        tx.executeWithoutResult(s->{
            assertTrue(inbox.marquerTraite(id));
            outbox.enregistrer("intervention.creee","2",id,Map.of("eventId",id));
        });
        var ligne=outboxRepo.findTop100ByStatutAndCreeLeBeforeOrderByIdAsc(0,Instant.now().plusSeconds(1))
                .stream().filter(row->id.equals(row.getEventId())).findFirst().orElseThrow();
        assertEquals(0,ligne.getStatut());
        verify(sender).envoyer(argThat(row->id.equals(row.getEventId())));
        ack.confirmer(ligne.getId());
        assertEquals(1,outboxRepo.findById(ligne.getId()).orElseThrow().getStatut());
        tx.executeWithoutResult(s->assertFalse(inbox.marquerTraite(id)));
        assertTrue(inboxRepo.existsById(id));
    }
}
