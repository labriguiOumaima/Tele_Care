package com.telecare.serviceinterventions.repository;

import com.telecare.serviceinterventions.entite.Intervention;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InterventionRepository extends JpaRepository<Intervention, Long> {

    Optional<Intervention> findByIdempotencyKey(String idempotencyKey);

    boolean existsByAlerteActive(Long alertId);

    List<Intervention> findByStatut(StatutIntervention statut);

    // Transitions conditionnelles : la condition d'etat est dans le SQL. 0 ligne = rejeu ou message tardif.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Intervention i SET i.statut = :nouveau WHERE i.id = :id AND i.statut IN :attendus")
    int transitionner(@Param("id") Long id,
                      @Param("nouveau") StatutIntervention nouveau,
                      @Param("attendus") Collection<StatutIntervention> attendus);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Intervention i SET i.statut = :nouveau, i.assistantId = :assistantId "
            + "WHERE i.id = :id AND i.statut IN :attendus")
    int affecter(@Param("id") Long id,
                 @Param("assistantId") Long assistantId,
                 @Param("nouveau") StatutIntervention nouveau,
                 @Param("attendus") Collection<StatutIntervention> attendus);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Intervention i SET i.statut = :nouveau, i.alerteActive = null "
            + "WHERE i.id = :id AND i.statut IN :attendus")
    int annuler(@Param("id") Long id,
                @Param("nouveau") StatutIntervention nouveau,
                @Param("attendus") Collection<StatutIntervention> attendus);
}
