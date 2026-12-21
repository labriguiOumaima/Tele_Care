package com.telecare.utilisateurs.repository;

import com.telecare.utilisateurs.entity.ReservationAssistant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReservationAssistantRepository extends JpaRepository<ReservationAssistant, Long> {

    Optional<ReservationAssistant> findByInterventionId(Long interventionId);
}
