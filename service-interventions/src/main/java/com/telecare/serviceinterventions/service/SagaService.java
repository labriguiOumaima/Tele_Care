package com.telecare.serviceinterventions.service;

import com.telecare.serviceinterventions.messaging.fiabilite.InboxService;
import com.telecare.contratevent.assistant.InterventionAssistantRefuseEvent;
import com.telecare.contratevent.assistant.InterventionAssistantReserveEvent;
import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireRefuseEvent;
import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent;
import com.telecare.contratevent.commun.Topics;
import com.telecare.contratevent.intervention.InterventionAnnuleeEvent;
import com.telecare.contratevent.intervention.InterventionConfirmeeEvent;
import com.telecare.serviceinterventions.messaging.SagaPublisher;
import com.telecare.serviceinterventions.repository.InterventionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.telecare.serviceinterventions.entite.StatutIntervention.*;

@Service
@Transactional
public class SagaService {

    private static final Logger log = LoggerFactory.getLogger(SagaService.class);

    private final InboxService inbox;
    private final InterventionRepository repository;
    private final SagaPublisher publisher;

    public SagaService(InterventionRepository repository, SagaPublisher publisher, InboxService inbox) {
        this.repository = repository;
        this.publisher = publisher;
        this.inbox = inbox;
    }

    public void beneficiaireValide(InterventionBeneficiaireValideEvent e) {
        if (!inbox.marquerTraite(e.eventId())) return;
        int lignes = repository.transitionner(e.intervention().id(), EN_ATTENTE_ASSISTANT,
                List.of(EN_ATTENTE_BENEFICIAIRE));
        if (lignes == 0) {
            ignorer(e.intervention().id(), "beneficiaire.valide");
        }
    }

    public void beneficiaireRefuse(InterventionBeneficiaireRefuseEvent e) {
        if (!inbox.marquerTraite(e.eventId())) return;
        Long id = e.intervention().id();
        if (repository.annuler(id, ANNULEE, List.of(EN_ATTENTE_BENEFICIAIRE)) == 0) {
            ignorer(id, "beneficiaire.refuse");
            return;
        }
        publisher.publierApresCommit(Topics.ANNULEE, id, InterventionAnnuleeEvent.depuis(
                e, e.intervention().avecStatut(ANNULEE.name()), e.motif()));
    }

    // Peut arriver AVANT beneficiaire.valide (topics differents) : deux etats acceptes
    public void assistantReserve(InterventionAssistantReserveEvent e) {
        if (!inbox.marquerTraite(e.eventId())) return;
        Long id = e.intervention().id();
        if (repository.affecter(id, e.intervention().assistantId(), AFFECTEE,
                List.of(EN_ATTENTE_BENEFICIAIRE, EN_ATTENTE_ASSISTANT)) == 0) {
            ignorer(id, "assistant.reserve");
            return;
        }
        publisher.publierApresCommit(Topics.CONFIRMEE, id, InterventionConfirmeeEvent.depuis(
                e, e.intervention().avecStatut(AFFECTEE.name())));
    }

    public void assistantRefuse(InterventionAssistantRefuseEvent e) {
        if (!inbox.marquerTraite(e.eventId())) return;
        Long id = e.intervention().id();
        if (repository.annuler(id, ANNULEE, List.of(EN_ATTENTE_BENEFICIAIRE, EN_ATTENTE_ASSISTANT)) == 0) {
            ignorer(id, "assistant.refuse");
            return;
        }
        publisher.publierApresCommit(Topics.ANNULEE, id, InterventionAnnuleeEvent.depuis(
                e, e.intervention().avecStatut(ANNULEE.name()), e.motif()));
    }

    // Aucune republication ici, sinon l'annulation s'auto-alimenterait
    public void annulee(InterventionAnnuleeEvent e) {
        if (!inbox.marquerTraite(e.eventId())) return;
        Long id = e.intervention().id();
        if (repository.annuler(id, ANNULEE, List.of(EN_ATTENTE_ASSISTANT, AFFECTEE)) == 0) {
            ignorer(id, "annulee");
        }
    }

    private void ignorer(Long id, String fait) {
        log.info("Intervention {} : {} ignore (rejeu ou message tardif)", id, fait);
    }
}
