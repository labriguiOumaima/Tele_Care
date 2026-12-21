package com.telecare.serviceinterventions.mapper;

import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.serviceinterventions.entite.Intervention;
import org.springframework.stereotype.Component;

/** Seul endroit du projet qui transforme l'entite en payload. */
@Component
public class InterventionPayloadMapper {

    public InterventionPayload toPayload(Intervention i) {
        return new InterventionPayload(i.getId(), i.getAlertId(), i.getBeneficiaryId(), i.getAssistantId(),
                null, null, i.getDateDemande(), i.getStatut().name());
    }
}
