package com.telecare.serviceinterventions.entite;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "intervention")
public class Intervention {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Référence distante vers l'alerte (service-alertes) : pas de clé étrangère
    @Column(nullable = false)
    private Long alertId;

    // Vaut alertId tant que l'intervention n'est pas annulée : une seule intervention active par alerte
    @Column(unique = true)
    private Long alerteActive;

    // Devient le correlationId de tous les événements
    @Column(unique = true, length = 100)
    private String idempotencyKey;

    private java.time.Instant dateDemande;

    private Long beneficiaryId;

    // Rempli à la réservation si l'appelant n'a pas choisi d'assistant
    private Long assistantId;

    private LocalDateTime heureArrivee;

    @Column(length = 2000)
    private String compteRendu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutIntervention statut = StatutIntervention.EN_ATTENTE_BENEFICIAIRE;

    public Intervention() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getAlertId() { return alertId; }
    public void setAlertId(Long alertId) { this.alertId = alertId; }
    public Long getAlerteActive() { return alerteActive; }
    public void setAlerteActive(Long alerteActive) { this.alerteActive = alerteActive; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public java.time.Instant getDateDemande() { return dateDemande; }
    public void setDateDemande(java.time.Instant dateDemande) { this.dateDemande = dateDemande; }
    public Long getBeneficiaryId() { return beneficiaryId; }
    public void setBeneficiaryId(Long beneficiaryId) { this.beneficiaryId = beneficiaryId; }
    public Long getAssistantId() { return assistantId; }
    public void setAssistantId(Long assistantId) { this.assistantId = assistantId; }

    public LocalDateTime getHeureArrivee() { return heureArrivee; }
    public void setHeureArrivee(LocalDateTime heureArrivee) { this.heureArrivee = heureArrivee; }

    public String getCompteRendu() { return compteRendu; }
    public void setCompteRendu(String compteRendu) { this.compteRendu = compteRendu; }

    public StatutIntervention getStatut() { return statut; }
    public void setStatut(StatutIntervention statut) { this.statut = statut; }
}