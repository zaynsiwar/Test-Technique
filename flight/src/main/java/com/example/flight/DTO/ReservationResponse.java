package com.example.flight.DTO;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;
@Getter
@Setter
@Data
public class ReservationResponse {
    private UUID volId;


    private String passagerNom;
    private String passagerEmail;
    private int nombrePlaces;
    private LocalDateTime dateReservation;

    private VolSummary vol;

    @Data
    public static class VolSummary {
        private Long id;
        private String villeDepart;
        private String villeArrivee;
        private int capacite;
        private int placesDisponibles;
    }
}
