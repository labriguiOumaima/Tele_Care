package com.assistance.alertes.repository.evenement;
import com.assistance.alertes.entity.evenement.ProcessedEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {}
