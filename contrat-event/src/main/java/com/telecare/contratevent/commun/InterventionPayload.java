package com.telecare.contratevent.commun;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
@JsonIgnoreProperties(ignoreUnknown = true)
public record InterventionPayload(Long id, Long alertId, Long beneficiaryId, Long assistantId,
    String nomBeneficiaire, String emailContact, @JsonFormat(shape=JsonFormat.Shape.STRING) Instant dateDemande,
    String statut, String nomAssistant, String emailAssistant) {
    public InterventionPayload(Long id,Long alertId,Long beneficiaryId,Long assistantId,String nomBeneficiaire,
                               String emailContact,Instant dateDemande,String statut) {
        this(id,alertId,beneficiaryId,assistantId,nomBeneficiaire,emailContact,dateDemande,statut,null,null);
    }
    public InterventionPayload avecStatut(String nouveau) {
        return new InterventionPayload(id,alertId,beneficiaryId,assistantId,nomBeneficiaire,emailContact,dateDemande,nouveau,nomAssistant,emailAssistant);
    }
    public InterventionPayload avecBeneficiaire(String nom,String email) {
        return new InterventionPayload(id,alertId,beneficiaryId,assistantId,nom,email,dateDemande,statut,nomAssistant,emailAssistant);
    }
    public InterventionPayload avecAssistant(Long assistant) {return avecAssistant(assistant,nomAssistant,emailAssistant);}
    public InterventionPayload avecAssistant(Long assistant,String nom,String email) {
        return new InterventionPayload(id,alertId,beneficiaryId,assistant,nomBeneficiaire,emailContact,dateDemande,statut,nom,email);
    }
}
