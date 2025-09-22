package com.example.flight.model;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Entity
@Table(name = "vols")
@Getter
@Setter
public class Vol {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Version
    private Integer version;

    @Column(name = "ville_depart", nullable = false)
    private String villeDepart;

    @Column(name = "ville_arrivee", nullable = false)
    private String villeArrivee;

    @Column(name = "date_depart", nullable = false)
    private LocalDateTime dateDepart;

    @Column(name = "date_arrivee", nullable = false)
    private LocalDateTime dateArrivee;

    @Column(name = "temps_trajet")
    private Integer tempsTrajet;

    @Column(name = "prix", nullable = false)
    private Double prix;

    @Column(name = "capacite", nullable = false)
    private Integer capacite;

    @Column(name = "places_disponibles", nullable = false)
    private Integer placesDisponibles;

    @PrePersist
    public void prePersist() {
        if (this.placesDisponibles == null) {
            this.placesDisponibles = this.capacite;
        }
    }


    public Vol() {}
}