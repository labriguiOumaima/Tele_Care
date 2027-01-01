package com.telecare.contratevent.intervention;
import com.telecare.contratevent.commun.InterventionPayload;
import com.telecare.contratevent.commun.EnvelopeEvenement;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
public record InterventionSuiviEvent(UUID eventId,int eventVersion,String occurredAt,String correlationId,UUID causationId,
        InterventionPayload intervention,LocalDateTime heureArrivee,String compteRendu,boolean supprimee)
        implements EnvelopeEvenement {
    public static InterventionSuiviEvent creer(String cle,InterventionPayload p,LocalDateTime arrivee,String rendu,boolean supprimee){
        return new InterventionSuiviEvent(UUID.randomUUID(),1,Instant.now().toString(),cle,null,p,arrivee,rendu,supprimee);
    }
}
