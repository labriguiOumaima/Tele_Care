package com.telecare.beneficiaires.servicebeneficiaires.repository.evenement;
import com.telecare.beneficiaires.servicebeneficiaires.entity.evenement.ProcessedEvent;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {}
