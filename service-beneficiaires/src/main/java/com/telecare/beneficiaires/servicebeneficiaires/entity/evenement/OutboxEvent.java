package com.telecare.beneficiaires.servicebeneficiaires.entity.evenement;
import jakarta.persistence.*;
import java.util.UUID;
import java.time.Instant;
@Entity
@Table(name="outbox_event", indexes=@Index(name="idx_outbox_pending", columnList="statut,cree_le"))
public class OutboxEvent {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="event_id",nullable=false,unique=true) private UUID eventId;
    @Column(name="cle_partition",nullable=false) private String clePartition;
    @Column(nullable=false) private String topic;
    @Lob @Column(nullable=false) private String payload;
    @Column(nullable=false) private int statut=0;
    @Column(name="cree_le",nullable=false) private Instant creeLe=Instant.now();
    @Column(name="envoye_le") private Instant envoyeLe;
    protected OutboxEvent() {}
    public OutboxEvent(UUID eventId,String clePartition,String topic,String payload) {
        this.eventId=eventId; this.clePartition=clePartition; this.topic=topic; this.payload=payload;
    }
    public Long getId() {return id;}
    public UUID getEventId() {return eventId;}
    public String getClePartition() {return clePartition;}
    public String getTopic() {return topic;}
    public String getPayload() {return payload;}
    public int getStatut() {return statut;}
    public Instant getCreeLe() {return creeLe;}
    public Instant getEnvoyeLe() {return envoyeLe;}
}
