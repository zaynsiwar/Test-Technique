package com.example.flight.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "reservation_audits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReservationAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "vol_id", nullable = false)
    private UUID volId;

    @Column(name = "email_passager", nullable = false)
    private String emailPassager;

    @Column(name = "places_demandees", nullable = false)
    private Integer placesDemandees;

    @Column(name = "places_disponibles_avant", nullable = false)
    private Integer placesDisponiblesAvant;

    @Column(name = "statut", nullable = false)
    private String statut;

    @Column(name = "message_erreur")
    private String messageErreur;
}
