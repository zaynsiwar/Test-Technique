package com.example.flight.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.DynamicInsert;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "reservations")
@Getter
@Setter
@DynamicInsert
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Version
    private Integer version; // ou Long


    private UUID volId;

    private String passagerNom;
@Email
    private String passagerEmail;

    private Integer nombrePlaces;

    private LocalDateTime dateReservation;
    public Reservation() {}

}
