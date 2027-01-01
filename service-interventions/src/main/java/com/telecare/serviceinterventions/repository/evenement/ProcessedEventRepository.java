package com.telecare.serviceinterventions.repository.evenement;
import com.telecare.serviceinterventions.entite.evenement.ProcessedEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {}
