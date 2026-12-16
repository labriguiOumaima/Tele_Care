package com.telecare.serviceinterventions.service;

import com.telecare.serviceinterventions.dto.InterventionDetailDto;
import com.telecare.serviceinterventions.entite.Intervention;
import com.telecare.serviceinterventions.entite.StatutIntervention;
import com.telecare.serviceinterventions.event.EmergencyResolvedEvent;
import com.telecare.serviceinterventions.exception.InterventionExistanteException;
import com.telecare.serviceinterventions.exception.RessourceIntrouvableException;
import com.telecare.serviceinterventions.exception.TransitionInterditeException;
import com.telecare.serviceinterventions.feignClient.AlerteDto;
import com.telecare.serviceinterventions.feignClient.ProtocolDto;
import com.telecare.serviceinterventions.feignClient.ResilientRequests;
import com.telecare.serviceinterventions.messaging.ClotureEventPublisher;
import com.telecare.serviceinterventions.messaging.SagaPublisher;
import com.telecare.serviceinterventions.mapper.InterventionPayloadMapper;
import com.telecare.contratevent.commun.Topics;
import com.telecare.contratevent.intervention.InterventionCreeeEvent;
import com.telecare.contratevent.intervention.InterventionAnnuleeEvent;
import com.telecare.serviceinterventions.repository.InterventionRepository;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class InterventionService {

    private final InterventionRepository interventionRepository;
    private final ResilientRequests resilientRequests;
    private final ClotureEventPublisher clotureEventPublisher;
    private final SagaPublisher sagaPublisher;
    private final InterventionPayloadMapper payloadMapper;

    public InterventionService(InterventionRepository interventionRepository,
                               ResilientRequests resilientRequests,
                               ClotureEventPublisher clotureEventPublisher,
                               SagaPublisher sagaPublisher,
                               InterventionPayloadMapper payloadMapper) {
        this.interventionRepository = interventionRepository;
        this.resilientRequests = resilientRequests;
        this.clotureEventPublisher = clotureEventPublisher;
        this.sagaPublisher = sagaPublisher;
        this.payloadMapper = payloadMapper;
    }

    public List<Intervention> getAllInterventions(StatutIntervention statut) {
        if (statut == null) {
            return interventionRepository.findAll();
        }
        return interventionRepository.findByStatut(statut);
    }

    public Intervention getInterventionById(Long id) {
        return interventionRepository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Intervention introuvable : " + id));
    }

    @RateLimiter(name = "consultation", fallbackMethod = "consultationLimitee")
    @Transactional(readOnly = true)
    public InterventionDetailDto getInterventionDetail(Long id) {
        Intervention intervention = getInterventionById(id);
        // Methode tolerante (cache ou objet vide) via ResilientRequests
        AlerteDto alerte = resilientRequests.getAlerteByIdFb(intervention.getAlertId());

        String typeAlerte = alerte != null ? alerte.type() : null;
        String graviteAlerte = alerte != null ? alerte.gravite() : null;
        String statutAlerte = alerte != null ? alerte.statut() : null;

        // Methode tolerante pour le protocole : null si le service est indisponible
        ProtocolDto protocole = typeAlerte != null
                ? resilientRequests.getProtocolByTypeFb(typeAlerte)
                : null;

        return new InterventionDetailDto(
                intervention.getId(),
                intervention.getAlertId(),
                intervention.getAssistantId(),
                intervention.getHeureArrivee(),
                intervention.getCompteRendu(),
                intervention.getStatut(),
                typeAlerte,
                graviteAlerte,
                statutAlerte,
                protocole != null ? protocole.etapes() : null,
                protocole != null ? protocole.niveauPriorite() : null);
    }

    // Repli du RateLimiter : donnees locales seulement, sans appel Feign
    public InterventionDetailDto consultationLimitee(Long id, RequestNotPermitted cause) {
        Intervention intervention = getInterventionById(id);
        return new InterventionDetailDto(
                intervention.getId(),
                intervention.getAlertId(),
                intervention.getAssistantId(),
                intervention.getHeureArrivee(),
                intervention.getCompteRendu(),
                intervention.getStatut(),
                null,   // typeAlerte
                null,   // graviteAlerte
                null,   // statutAlerte
                null,   // etapes du protocole
                null);  // niveauPriorite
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
        return interventionRepository.save(intervention);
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
        return interventionRepository.save(intervention);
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
        apresCommit(() -> clotureEventPublisher.publierCloture(event));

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
        interventionRepository.delete(intervention);
    }

    // Execute l'action seulement si la transaction est validee (commit)
    private void apresCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}