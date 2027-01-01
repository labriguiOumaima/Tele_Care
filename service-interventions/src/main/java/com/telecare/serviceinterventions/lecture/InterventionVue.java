package com.telecare.serviceinterventions.lecture;

import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import com.telecare.serviceinterventions.dto.InterventionDto;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name="intervention_vue")
public class InterventionVue {
    @Id private Long id;
    private Long alertId;
    private Long beneficiaryId;
    private Long assistantId;
    private String nomBeneficiaire;
    private String emailContact;
    private String nomAssistant;
    private String emailAssistant;
    private Instant dateDemande;
    private LocalDateTime heureArrivee;
    @Column(length=2000) private String compteRendu;
    @Column(length=1000) private String motif;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private StatutIntervention statut=StatutIntervention.EN_ATTENTE_BENEFICIAIRE;
    private boolean supprimee;
    private Instant dernierSuivi;
    @Version private Long version;

    protected InterventionVue() {}
    public InterventionVue(Long id) {this.id=id;}
    public void appliquer(InterventionPayload p, StatutIntervention cible, String motif) {
        this.alertId=p.alertId(); this.beneficiaryId=p.beneficiaryId();
        if (p.assistantId()!=null) this.assistantId=p.assistantId();
        if (p.dateDemande()!=null) this.dateDemande=p.dateDemande();
        if (p.nomBeneficiaire()!=null) this.nomBeneficiaire=p.nomBeneficiaire();
        if (p.emailContact()!=null) this.emailContact=p.emailContact();
        if (p.nomAssistant()!=null) this.nomAssistant=p.nomAssistant();
        if (p.emailAssistant()!=null) this.emailAssistant=p.emailAssistant();
        this.statut=cible;
        if(motif!=null) this.motif=motif;
    }
    public InterventionDto toDto() {return new InterventionDto(id,alertId,beneficiaryId,assistantId,heureArrivee,compteRendu,statut);}
    public Long getId(){return id;}
    public Long getAlertId(){return alertId;}
    public Long getBeneficiaryId(){return beneficiaryId;}
    public Long getAssistantId(){return assistantId;}
    public String getNomBeneficiaire(){return nomBeneficiaire;}
    public String getEmailContact(){return emailContact;}
    public String getNomAssistant(){return nomAssistant;}
    public String getEmailAssistant(){return emailAssistant;}
    public Instant getDateDemande(){return dateDemande;}
    public LocalDateTime getHeureArrivee(){return heureArrivee;}
    public String getCompteRendu(){return compteRendu;}
    public String getMotif(){return motif;}
    public StatutIntervention getStatut(){return statut;}
    public boolean isSupprimee(){return supprimee;}
}
