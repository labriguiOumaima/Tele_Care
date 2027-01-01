package com.telecare.utilisateurs.service;

import com.telecare.utilisateurs.messaging.fiabilite.InboxService;
import com.telecare.contratevent.assistant.InterventionAssistantRefuseEvent;
import com.telecare.contratevent.assistant.InterventionAssistantReserveEvent;
import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent;
import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.contratevent.commun.Topics;
import com.telecare.utilisateurs.entity.ReservationAssistant;
import com.telecare.utilisateurs.entity.StatutReservation;
import com.telecare.utilisateurs.entity.Utilisateur;
import com.telecare.utilisateurs.messaging.SagaPublisher;
import com.telecare.utilisateurs.repository.ReservationAssistantRepository;
import com.telecare.utilisateurs.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Verification, reservation et insertion dans UNE seule transaction. */
@Service
@Transactional
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);

    private final InboxService inbox;
    private final UtilisateurRepository utilisateurs;
    private final ReservationAssistantRepository reservations;
    private final SagaPublisher publisher;

    public ReservationService(UtilisateurRepository utilisateurs, ReservationAssistantRepository reservations,
                              SagaPublisher publisher, InboxService inbox) {
        this.utilisateurs = utilisateurs;
        this.reservations = reservations;
        this.publisher = publisher;
        this.inbox = inbox;
    }

    public void reserver(InterventionBeneficiaireValideEvent event) {
        if (!inbox.marquerTraite(event.eventId())) return;
        InterventionPayload p = event.intervention();
        if (reservations.findByInterventionId(p.id()).isPresent()) {
            log.info("Rejeu : reservation deja presente pour l'intervention {}", p.id());
            return;
        }
        Long assistantId = null;
        if (p.assistantId() != null) {
            if (utilisateurs.reserver(p.assistantId()) == 1) {
                assistantId = p.assistantId();
            }
        } else {
            for (Utilisateur u : utilisateurs.findByRoleIgnoreCaseAndActifTrueOrderById("ASSISTANT")) {
                Long candidat = u.getId();
                if (utilisateurs.reserver(candidat) == 1) {
                    assistantId = candidat;
                    break;
                }
            }
        }
        if (assistantId == null) {
            String motif = p.assistantId() == null ? "Aucun assistant disponible"
                    : "Assistant " + p.assistantId() + " indisponible ou invalide";
            publisher.publierApresCommit(Topics.ASSISTANT_REFUSE, p.id(),
                    InterventionAssistantRefuseEvent.depuis(event, enrichirAssistant(p, p.assistantId()), motif));
            return;
        }
        reservations.save(new ReservationAssistant(p.id(), assistantId));
        publisher.publierApresCommit(Topics.ASSISTANT_RESERVE, p.id(),
                InterventionAssistantReserveEvent.depuis(event, enrichirAssistant(p, assistantId)));
    }

    private InterventionPayload enrichirAssistant(InterventionPayload p, Long assistantId) {
        if (assistantId==null) return p;
        return utilisateurs.findById(assistantId)
                .map(u->p.avecAssistant(assistantId,u.getNom(),u.getEmail()))
                .orElseGet(()->p.avecAssistant(assistantId));
    }

    /** Liberation idempotente : seule une reservation ACQUISE rend l'assistant disponible. */
    public void liberer(java.util.UUID eventId, Long interventionId) {
        if (!inbox.marquerTraite(eventId)) return;
        liberer(interventionId);
    }

    public void liberer(Long interventionId) {
        reservations.findByInterventionId(interventionId)
                .filter(r -> r.getStatut() == StatutReservation.ACQUISE)
                .ifPresent(r -> {
                    r.liberer();
                    reservations.save(r);
                    utilisateurs.liberer(r.getAssistantId());
                    log.info("Assistant {} libere (intervention {})", r.getAssistantId(), interventionId);
                });
    }
}
