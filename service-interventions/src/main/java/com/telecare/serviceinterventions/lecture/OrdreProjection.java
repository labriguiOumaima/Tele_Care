package com.telecare.serviceinterventions.lecture;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import static com.telecare.serviceinterventions.entite.StatutIntervention.*;
public final class OrdreProjection {
    private OrdreProjection(){}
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
