package com.telecare.serviceinterventions.lecture;
import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.telecare.serviceinterventions.entite.StatutIntervention.*;
@Service
public class ProjectionService {
    private final InterventionVueRepository vues;
    public ProjectionService(InterventionVueRepository vues) {this.vues=vues;}
    @Transactional
    public void projeter(InterventionPayload payload, StatutIntervention cible, String motif) {
        InterventionVue vue=vues.findById(payload.id()).orElseGet(()->new InterventionVue(payload.id()));
        vue.appliquer(payload,cible,motif);
        vues.save(vue);
    }
}
