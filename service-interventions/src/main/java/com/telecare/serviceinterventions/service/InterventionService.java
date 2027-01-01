package com.telecare.serviceinterventions.service;

import com.telecare.serviceinterventions.entite.Intervention;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import com.telecare.serviceinterventions.event.EmergencyResolvedEvent;
import com.telecare.serviceinterventions.exception.InterventionExistanteException;
import com.telecare.serviceinterventions.exception.RessourceIntrouvableException;
import com.telecare.serviceinterventions.exception.TransitionInterditeException;
import com.telecare.serviceinterventions.messaging.ClotureEventPublisher;
import com.telecare.serviceinterventions.messaging.SagaPublisher;
import com.telecare.serviceinterventions.mapper.InterventionPayloadMapper;
import com.telecare.contratevent.commun.Topics;
import com.telecare.contratevent.intervention.InterventionCreeeEvent;
import com.telecare.contratevent.intervention.InterventionAnnuleeEvent;
import com.telecare.serviceinterventions.repository.InterventionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.telecare.serviceinterventions.lecture.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class InterventionService {

    private final InterventionRepository interventionRepository;
    private final InterventionVueRepository vues;
    private final com.telecare.serviceinterventions.messaging.fiabilite.InboxService inbox;
    private final ClotureEventPublisher clotureEventPublisher;
    private final SagaPublisher sagaPublisher;
    private final InterventionPayloadMapper payloadMapper;

    public InterventionService(InterventionRepository interventionRepository,
                               ClotureEventPublisher clotureEventPublisher,
                               SagaPublisher sagaPublisher,
                               InterventionPayloadMapper payloadMapper, InterventionVueRepository vues, com.telecare.serviceinterventions.messaging.fiabilite.InboxService inbox) {
        this.interventionRepository = interventionRepository;
        this.clotureEventPublisher = clotureEventPublisher;
        this.sagaPublisher = sagaPublisher;
        this.payloadMapper = payloadMapper;
        this.vues = vues;
        this.inbox = inbox;
    }

    // Lecture du modele d'ecriture reservee aux commandes metier.
    private Intervention getInterventionById(Long id) {
        return interventionRepository.findById(id).orElseThrow(() ->
                new RessourceIntrouvableException("Intervention introuvable : " + id));
    }

    @Transactional
    public Intervention creerDepuisAlerte(Intervention intervention, java.util.UUID eventId) {
        if(eventId!=null && !inbox.marquerTraite(eventId)) return null;
        return creerIntervention(intervention,"alert-"+intervention.getAlertId());
    }

    /** Enregistre et publie : aucun appel Feign, la confirmation arrive par evenements. */
    @Transactional
    public Intervention creerIntervention(Intervention intervention, String idempotencyKey) {
        String cle = (idempotencyKey == null || idempotencyKey.isBlank())
                ? UUID.randomUUID().toString() : idempotencyKey;
        var existante = interventionRepository.findByIdempotencyKey(cle);
        if (existante.isPresent()) {
            if (!existante.get().getAlertId().equals(intervention.getAlertId())) {
                throw new TransitionInterditeException("Idempotency-Key deja utilisee pour une autre alerte");
            }
            return existante.get();
        }
        if (interventionRepository.existsByAlerteActive(intervention.getAlertId())) {
            throw new InterventionExistanteException(intervention.getAlertId());
        }
        intervention.setId(null);
        intervention.setIdempotencyKey(cle);
        intervention.setAlerteActive(intervention.getAlertId());
        intervention.setDateDemande(java.time.Instant.now());
        intervention.setStatut(StatutIntervention.EN_ATTENTE_BENEFICIAIRE);
        Intervention enregistree = interventionRepository.save(intervention);

        InterventionVue vue = new InterventionVue(enregistree.getId());
        vue.appliquer(payloadMapper.toPayload(enregistree), StatutIntervention.EN_ATTENTE_BENEFICIAIRE, null);
        vues.save(vue);
        sagaPublisher.publierApresCommit(Topics.CREEE, enregistree.getId(),
                InterventionCreeeEvent.creer(cle, payloadMapper.toPayload(enregistree)));
        return enregistree;
    }

    @Transactional
    public Intervention enregistrerArrivee(Long id, LocalDateTime heureArrivee) {
        Intervention intervention = getInterventionById(id);
        if (intervention.getStatut() != StatutIntervention.AFFECTEE) {
            throw new TransitionInterditeException(
                    "L'arrivee ne peut etre enregistree que pour une intervention AFFECTEE (statut actuel : "
                            + intervention.getStatut() + ")");
        }
        intervention.setHeureArrivee(heureArrivee != null ? heureArrivee : LocalDateTime.now());
        intervention.setStatut(StatutIntervention.SUR_PLACE);
        Intervention resultat=interventionRepository.save(intervention);
        publierSuivi(resultat,false);
        return resultat;
    }

    @Transactional
    public Intervention redigerCompteRendu(Long id, String compteRendu) {
        Intervention intervention = getInterventionById(id);
        if (intervention.getStatut() != StatutIntervention.SUR_PLACE) {
            throw new TransitionInterditeException(
                    "Le compte-rendu ne peut etre redige que pour une intervention SUR_PLACE (statut actuel : "
                            + intervention.getStatut() + ")");
        }
        intervention.setCompteRendu(compteRendu);
        Intervention resultat=interventionRepository.save(intervention);
        publierSuivi(resultat,false);
        return resultat;
    }

    @Transactional
    public Intervention cloturer(Long id) {
        Intervention intervention = getInterventionById(id);
        if (intervention.getStatut() != StatutIntervention.SUR_PLACE) {
            throw new TransitionInterditeException(
                    "La cloture n'est possible que pour une intervention SUR_PLACE (statut actuel : "
                            + intervention.getStatut() + ")");
        }
        if (intervention.getCompteRendu() == null || intervention.getCompteRendu().isBlank()) {
            throw new TransitionInterditeException("Le compte-rendu doit etre redige avant la cloture");
        }
        intervention.setStatut(StatutIntervention.CLOTUREE);
        Intervention enregistree = interventionRepository.save(intervention);

        // Publication de emergency-resolved APRES le commit en base
        EmergencyResolvedEvent event = new EmergencyResolvedEvent(
                UUID.randomUUID().toString(),
                enregistree.getId(),
                enregistree.getAlertId(),
                enregistree.getBeneficiaryId(),
                enregistree.getCompteRendu(),
                LocalDateTime.now());
        clotureEventPublisher.publierCloture(event);
        publierSuivi(enregistree,false);

        return enregistree;
    }

    /** Demande l'annulation d'une intervention confirmee : publie le fait, les consommateurs compensent. */
    @Transactional
    public Intervention demanderAnnulation(Long id) {
        Intervention intervention = getInterventionById(id);
        if (intervention.getStatut() != StatutIntervention.AFFECTEE) {
            throw new TransitionInterditeException(
                    "Seule une intervention AFFECTEE peut etre annulee (statut actuel : "
                            + intervention.getStatut() + ")");
        }
        sagaPublisher.publierApresCommit(Topics.ANNULEE, id, InterventionAnnuleeEvent.demandee(
                intervention.getIdempotencyKey(),
                payloadMapper.toPayload(intervention).avecStatut(StatutIntervention.ANNULEE.name()),
                "Annulation demandee"));
        return intervention;
    }

    @Transactional
    public void supprimerIntervention(Long id) {
        Intervention intervention = getInterventionById(id);
        if (intervention.getStatut() != StatutIntervention.ANNULEE) {
            throw new TransitionInterditeException(
                    "Seule une intervention ANNULEE peut etre supprimee (statut actuel : "
                            + intervention.getStatut() + ")");
        }
        publierSuivi(intervention,true);
        interventionRepository.delete(intervention);
    }


    private void publierSuivi(Intervention i, boolean supprimee) {
        sagaPublisher.publierApresCommit("intervention.suivi",i.getId(),
                com.telecare.contratevent.intervention.InterventionSuiviEvent.creer(i.getIdempotencyKey(),payloadMapper.toPayload(i),i.getHeureArrivee(),i.getCompteRendu(),supprimee));
    }
}
