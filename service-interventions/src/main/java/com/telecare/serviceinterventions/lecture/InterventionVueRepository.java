package com.telecare.serviceinterventions.lecture;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface InterventionVueRepository extends JpaRepository<InterventionVue,Long> {
    List<InterventionVue> findBySupprimeeFalseOrderById();
    List<InterventionVue> findByStatutAndSupprimeeFalseOrderById(StatutIntervention statut);
    Optional<InterventionVue> findByIdAndSupprimeeFalse(Long id);
}
