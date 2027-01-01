package com.telecare.utilisateurs.repository.evenement;
import com.telecare.utilisateurs.entity.evenement.ProcessedEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {}
