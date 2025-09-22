package com.example.flight.event;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
public class ReservationAuditEvent {
    private final LocalDateTime timestamp;
    private final UUID volId;
    private final String emailPassager;
    private final int placesDemandees;
    private final int placesDisponiblesAvant;
    private final Status statut;
    private final String messageErreur;

    public Status getStatus() {
        return statut;
    }


    public enum Status {
        SUCCESS, FAILED
    }

    public ReservationAuditEvent(
            LocalDateTime timestamp,
            UUID volId,
            String emailPassager,
            int placesDemandees,
            int placesDisponiblesAvant,
            Status statut,
            String messageErreur
    ) {
        this.timestamp = timestamp;
        this.volId = volId;
        this.emailPassager = emailPassager;
        this.placesDemandees = placesDemandees;
        this.placesDisponiblesAvant = placesDisponiblesAvant;
        this.statut = statut;
        this.messageErreur = messageErreur;
    }
}
