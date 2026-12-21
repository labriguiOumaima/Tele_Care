package com.telecare.beneficiaires.servicebeneficiaires.messaging;

import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireRefuseEvent;
import com.telecare.contratevent.beneficiaire.InterventionBeneficiaireValideEvent;
import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.contratevent.commun.Topics;
import com.telecare.contratevent.intervention.InterventionCreeeEvent;
import com.telecare.beneficiaires.servicebeneficiaires.entity.Contact;
import com.telecare.beneficiaires.servicebeneficiaires.repository.BeneficiaryRepository;
import com.telecare.beneficiaires.servicebeneficiaires.repository.ContactRepository;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Regle : le beneficiaire existe ET possede au moins un contact avec e-mail. */
@Component
public class InterventionCreeeConsumer {

    private final BeneficiaryRepository beneficiaries;
    private final ContactRepository contacts;
    private final SagaPublisher publisher;

    public InterventionCreeeConsumer(BeneficiaryRepository beneficiaries, ContactRepository contacts,
                                     SagaPublisher publisher) {
        this.beneficiaries = beneficiaries;
        this.contacts = contacts;
        this.publisher = publisher;
    }

    @Transactional(readOnly = true)
    @KafkaListener(topics = Topics.CREEE, properties = {
            "value.deserializer=org.springframework.kafka.support.serializer.ErrorHandlingDeserializer",
            "spring.deserializer.value.delegate.class=org.springframework.kafka.support.serializer.JsonDeserializer",
            "spring.json.value.default.type=com.telecare.contratevent.intervention.InterventionCreeeEvent",
            "spring.json.use.type.headers=false",
            "spring.json.trusted.packages=com.telecare.contratevent.*"
    })
    public void recevoir(InterventionCreeeEvent event) {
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
