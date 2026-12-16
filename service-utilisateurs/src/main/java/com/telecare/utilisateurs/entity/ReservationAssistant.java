package com.telecare.utilisateurs.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "reservation_assistant")
public class ReservationAssistant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Garde d'idempotence : une seule reservation par intervention
    @Column(name = "intervention_id", nullable = false, unique = true)
    private Long interventionId;

    @Column(nullable = false)
    private Long assistantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation statut = StatutReservation.ACQUISE;

    protected ReservationAssistant() {
    }

    public ReservationAssistant(Long interventionId, Long assistantId) {
        this.interventionId = interventionId;
        this.assistantId = assistantId;
    }

    public Long getAssistantId() { return assistantId; }
    public StatutReservation getStatut() { return statut; }
    public void liberer() { this.statut = StatutReservation.LIBEREE; }
}
