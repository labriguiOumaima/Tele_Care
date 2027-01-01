package com.telecare.servicenotification.service;

import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.contratevent.intervention.InterventionConfirmeeEvent;
import com.telecare.servicenotification.feignClient.ResilientRequests;
import com.telecare.servicenotification.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    NotificationRepository repository;
    JavaMailSender mail;
    NotificationService service;

    @BeforeEach
    void setup() {
        repository = mock(NotificationRepository.class);
        mail = mock(JavaMailSender.class);
        var inbox = mock(com.telecare.servicenotification.messaging.fiabilite.InboxService.class);
        when(inbox.marquerTraite(any())).thenReturn(true);
        service = new NotificationService(repository, mock(ResilientRequests.class), mail, inbox);
        ReflectionTestUtils.setField(service, "from", "telecare@localhost.test");
    }

    InterventionConfirmeeEvent event() {
        return new InterventionConfirmeeEvent(UUID.randomUUID(), 1, Instant.now().toString(), "cle-1", null,
                new InterventionPayload(1L, 2L, 3L, 4L, "Nom", "family@example.test", Instant.now(), "AFFECTEE"));
    }

    @Test
    void sendsMailAndDeduplicates() {
        var event = event();
        when(repository.existsByEventId(event.eventId().toString())).thenReturn(false, true);
        service.notifierPriseEnCharge(event);
        service.notifierPriseEnCharge(event);
        verify(mail, times(1)).send(any(SimpleMailMessage.class));
        verify(repository, times(1)).save(any());
    }

    @Test
    void failedMailIsNotRecordedAsSent() {
        doThrow(new MailSendException("SMTP indisponible")).when(mail).send(any(SimpleMailMessage.class));
        assertThrows(MailSendException.class, () -> service.notifierPriseEnCharge(event()));
        verify(repository, never()).save(any());
    }
}
