package com.telecare.beneficiaires.servicebeneficiaires.entity.evenement;

import jakarta.persistence.*;
import java.util.UUID;
import java.time.Instant;

@Entity
@Table(name = "processed_event")
public class ProcessedEvent {
    @Id @Column(name="event_id", nullable=false)
    private UUID eventId;
    @Column(name="traite_le", nullable=false)
    private Instant traiteLe;
    protected ProcessedEvent() {}
    public ProcessedEvent(UUID eventId) { this.eventId=eventId; this.traiteLe=Instant.now(); }
    public UUID getEventId() { return eventId; }
    public Instant getTraiteLe() { return traiteLe; }
}
