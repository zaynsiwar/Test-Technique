package com.example.flight.DTO;

import jakarta.validation.constraints.Email;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.util.UUID;

@Data
public class ReservationRequest {

    @NotNull(message = "Le volId est obligatoire")
    private String volId;
    @Email
    private String emailPassager;
    @NotNull(message = "Le passager est obligatoire")
    private Passager passager;

    @Positive
    private Integer nombrePlaces;


    public void setNombrePlaces(int nombrePlaces) {
        this.nombrePlaces = nombrePlaces;
    }
}
