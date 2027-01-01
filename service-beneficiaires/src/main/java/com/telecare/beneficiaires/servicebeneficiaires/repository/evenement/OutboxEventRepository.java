package com.telecare.beneficiaires.servicebeneficiaires.repository.evenement;
import com.telecare.beneficiaires.servicebeneficiaires.entity.evenement.OutboxEvent;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
public interface OutboxEventRepository extends JpaRepository<OutboxEvent,Long> {
    List<OutboxEvent> findTop100ByStatutAndCreeLeBeforeOrderByIdAsc(int statut,Instant limite);
    @Modifying
    @Query("update OutboxEvent e set e.statut=1,e.envoyeLe=:date where e.id=:id and e.statut=0")
    int acquitter(@Param("id") Long id,@Param("date") Instant date);
}
