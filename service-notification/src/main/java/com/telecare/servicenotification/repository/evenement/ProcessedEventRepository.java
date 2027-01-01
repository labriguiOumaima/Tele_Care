package com.telecare.servicenotification.repository.evenement;
import com.telecare.servicenotification.entite.evenement.ProcessedEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {}
