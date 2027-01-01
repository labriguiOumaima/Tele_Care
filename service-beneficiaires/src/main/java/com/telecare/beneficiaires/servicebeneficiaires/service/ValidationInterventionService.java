package com.telecare.beneficiaires.servicebeneficiaires.service;
import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireRefuseEvent;
import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent;
import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.contratevent.commun.Topics;
import com.telecare.contratevent.intervention.InterventionCreeeEvent;
import com.telecare.beneficiaires.servicebeneficiaires.entity.Contact;
import com.telecare.beneficiaires.servicebeneficiaires.repository.BeneficiaryRepository;
import com.telecare.beneficiaires.servicebeneficiaires.repository.ContactRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.telecare.beneficiaires.servicebeneficiaires.messaging.SagaPublisher;
import com.telecare.beneficiaires.servicebeneficiaires.messaging.fiabilite.InboxService;
@Service
@Transactional
public class ValidationInterventionService {
    private final BeneficiaryRepository beneficiaries;
    private final ContactRepository contacts;
    private final SagaPublisher publisher;
    private final InboxService inbox;
    public ValidationInterventionService(BeneficiaryRepository beneficiaries, ContactRepository contacts, SagaPublisher publisher, InboxService inbox) {this.beneficiaries=beneficiaries;this.contacts=contacts;this.publisher=publisher;this.inbox=inbox;}
    public void traiter(InterventionCreeeEvent event) {
        if (!inbox.marquerTraite(event.eventId())) return;
        InterventionPayload p = event.intervention();
        var beneficiaire = beneficiaries.findById(p.beneficiaryId()).orElse(null);
        if (beneficiaire == null) {
            refuser(event, "Beneficiaire introuvable : " + p.beneficiaryId());
            return;
        }
        String email = contacts.findByBeneficiaryId(p.beneficiaryId()).stream()
                .map(Contact::getEmail)
                .filter(e -> e != null && !e.isBlank())
                .findFirst().orElse(null);
        if (email == null) {
            refuser(event, "Aucun contact avec e-mail pour le beneficiaire " + p.beneficiaryId());
            return;
        }
        publisher.publierApresCommit(Topics.BENEFICIAIRE_VALIDE, p.id(),
                InterventionBeneficiaireValideEvent.depuis(event, p.avecBeneficiaire(beneficiaire.getNom(), email)));
    }

    private void refuser(InterventionCreeeEvent event, String motif) {
        publisher.publierApresCommit(Topics.BENEFICIAIRE_REFUSE, event.intervention().id(),
                InterventionBeneficiaireRefuseEvent.depuis(event, event.intervention(), motif));
    }
}
