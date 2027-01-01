package com.telecare.serviceinterventions.lecture;
import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.contratevent.intervention.InterventionSuiviEvent;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import static com.telecare.serviceinterventions.entite.StatutIntervention.*;
@Service
public class ProjectionService {
    private final InterventionVueRepository vues;
    public ProjectionService(InterventionVueRepository vues) {this.vues=vues;}
    @Transactional
    public void projeter(InterventionPayload payload, StatutIntervention cible, String motif) {
        projeter(payload,cible,motif,false);
    }
    @Transactional
    public void projeter(InterventionPayload payload, StatutIntervention cible, String motif, boolean annulationExplicite) {
        InterventionVue vue=vues.findById(payload.id()).orElseGet(()->new InterventionVue(payload.id()));
        if(vue.isSupprimee()) return;
        if (!transitionAutorisee(vue.getStatut(),cible,annulationExplicite)) {
            // Rejeu inter-topics : enrichissement manquant seulement, jamais de regression.
            vue.completerInformations(payload);
            vues.save(vue);
            return;
        }
        vue.appliquer(payload,cible,motif);
        vues.save(vue);
    }
    @Transactional
    public void suivi(InterventionSuiviEvent event) {
        var p=event.intervention();
        InterventionVue vue=vues.findById(p.id()).orElseGet(()->new InterventionVue(p.id()));
        StatutIntervention cible=StatutIntervention.valueOf(p.statut());
        if(vue.isSupprimee() || !transitionAutorisee(vue.getStatut(),cible,event.supprimee())) return;
        vue.suivi(p,cible,Instant.parse(event.occurredAt()),event.heureArrivee(),event.compteRendu(),event.supprimee());
        vues.save(vue);
    }
    public static boolean transitionAutorisee(StatutIntervention courant,StatutIntervention cible,boolean annulationExplicite) {
        if(courant==cible) return true;
        if(courant==ANNULEE||courant==CLOTUREE) return false;
        if(cible==ANNULEE) return courant==EN_ATTENTE_BENEFICIAIRE||courant==EN_ATTENTE_ASSISTANT||(courant==AFFECTEE&&annulationExplicite);
        return rang(cible)>rang(courant);
    }
    private static int rang(StatutIntervention s) {
        return switch(s){case EN_ATTENTE_BENEFICIAIRE->0;case EN_ATTENTE_ASSISTANT->1;case AFFECTEE->2;case SUR_PLACE->3;case CLOTUREE,ANNULEE->4;};
    }
}
