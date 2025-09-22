package com.example.flight.controller;

import com.example.flight.DTO.ReservationRequest;
import com.example.flight.model.Reservation;
import com.example.flight.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;


    @GetMapping("/{id}")
    public ResponseEntity<Reservation> getReservation(@PathVariable String id) {
        UUID reservationId;
        try {
            reservationId = UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }

        Reservation reservation = reservationService.getReservation(reservationId);
        return ResponseEntity.ok(reservation);
    }
    @PostMapping
    public ResponseEntity<Reservation> reserver(@Valid @RequestBody ReservationRequest request) {
        Reservation reservation = reservationService.reservePlace(request);
        return ResponseEntity.ok(reservation);
    }
}
