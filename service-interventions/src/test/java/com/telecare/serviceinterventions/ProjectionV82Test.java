package com.telecare.serviceinterventions;

import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.serviceinterventions.lecture.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;
import static com.telecare.serviceinterventions.entite.StatutIntervention.*;

@ActiveProfiles("test")
@SpringBootTest(properties={"spring.cloud.config.enabled=false","spring.config.import=","spring.kafka.listener.auto-startup=false"})
class ProjectionV82Test {
    @Autowired ProjectionService projection;
    @Autowired InterventionQueryService queries;
    @Test void lectureAutonomeEtOrdre() {
        long id=987654321L;
        var p=new InterventionPayload(id,7L,8L,9L,"Beneficiaire","famille@example.test",Instant.now(),"EN_ATTENTE_ASSISTANT","Assistant","assistant@example.test");
        projection.projeter(p,AFFECTEE,null);
        projection.projeter(p,EN_ATTENTE_ASSISTANT,null);
        var vue=queries.detail(id);
        assertEquals(AFFECTEE,vue.statut());
        assertEquals("Beneficiaire",vue.nomBeneficiaire());
        assertEquals("Assistant",vue.nomAssistant());
        projection.projeter(p,ANNULEE,"Annulation",true);
        projection.projeter(p,AFFECTEE,null);
        assertEquals(ANNULEE,queries.lire(id).statut());
        assertEquals("Annulation",queries.detail(id).motif());
    }
}
