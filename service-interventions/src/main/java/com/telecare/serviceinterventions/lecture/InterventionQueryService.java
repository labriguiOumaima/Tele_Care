package com.telecare.serviceinterventions.lecture;
import com.telecare.serviceinterventions.dto.InterventionDto;
import com.telecare.serviceinterventions.dto.InterventionDetailDto;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import com.telecare.serviceinterventions.exception.RessourceIntrouvableException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
@Transactional(readOnly=true)
public class InterventionQueryService {
    private final InterventionVueRepository vues;
    private final AlerteVueRepository alertes;
    public InterventionQueryService(InterventionVueRepository vues,AlerteVueRepository alertes){this.vues=vues;this.alertes=alertes;}
    private InterventionVue chercher(Long id){return vues.findByIdAndSupprimeeFalse(id).orElseThrow(()->new RessourceIntrouvableException("Vue intervention introuvable : "+id));}
    public List<InterventionDto> lister(StatutIntervention statut){
        return (statut==null?vues.findBySupprimeeFalseOrderById():vues.findByStatutAndSupprimeeFalseOrderById(statut)).stream().map(InterventionVue::toDto).toList();
    }
    public InterventionDto lire(Long id){return chercher(id).toDto();}
    public InterventionDetailDto detail(Long id){
        var v=chercher(id);
        var a=alertes.findById(v.getAlertId()).orElse(null);
        return new InterventionDetailDto(v.getId(),v.getAlertId(),v.getAssistantId(),v.getHeureArrivee(),v.getCompteRendu(),v.getStatut(),
            a==null?null:a.getType(),a==null?null:a.getGravite(),a==null?null:a.getStatut(),a==null?null:a.getProtocoleEtapes(),a==null?null:a.getProtocoleNiveauPriorite(),
            v.getBeneficiaryId(),v.getNomBeneficiaire(),v.getEmailContact(),v.getNomAssistant(),v.getEmailAssistant(),v.getMotif());
    }
}
