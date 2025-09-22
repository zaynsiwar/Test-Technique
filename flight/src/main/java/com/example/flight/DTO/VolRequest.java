package com.example.flight.DTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;


import java.time.LocalDateTime;

@AllArgsConstructor
@Data
public class VolRequest {

    @NotBlank(message = "La ville de départ ne peut pas être vide")
    private String villeDepart;

    @NotBlank(message = "La ville d'arrivée ne peut pas être vide")
    private String villeArrivee;
    private LocalDateTime dateDepart;
    private LocalDateTime dateArrivee;

    @Positive(message = "Le temps de trajet doit être positif")
    private Integer tempsTrajet;

    @NotNull(message = "Le prix ne peut pas être nul")
    private Double prix;

    @Positive(message = "La capacité maximale doit être positive")
    private Integer capacite;

    public VolRequest() {}
}
