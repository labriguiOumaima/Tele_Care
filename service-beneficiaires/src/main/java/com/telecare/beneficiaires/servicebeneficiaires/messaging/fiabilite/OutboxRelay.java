package com.telecare.beneficiaires.servicebeneficiaires.messaging.fiabilite;
import com.telecare.beneficiaires.servicebeneficiaires.repository.evenement.OutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.time.Instant;
@Configuration
@EnableScheduling
public class OutboxRelay {
    private final OutboxEventRepository repository;
    private final OutboxSender sender;
    @Value("${app.outbox.age-minimal-ms:30000}") private long ageMinimal;
    public OutboxRelay(OutboxEventRepository repository,OutboxSender sender) {this.repository=repository;this.sender=sender;}
    @Scheduled(fixedDelayString="${app.outbox.periode-ms:30000}")
    public void reprendre() {
        repository.findTop100ByStatutAndCreeLeBeforeOrderByIdAsc(0,Instant.now().minusMillis(ageMinimal))
                .forEach(sender::envoyer);
    }
}
