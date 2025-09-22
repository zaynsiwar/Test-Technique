package com.example.flight.service;

import com.example.flight.DTO.ReservationRequest;
import com.example.flight.event.ReservationAuditEvent;
import com.example.flight.exception.PlacesInsuffisantesException;
import com.example.flight.exception.VolNotFoundException;
import com.example.flight.model.Reservation;
import com.example.flight.model.Vol;
import com.example.flight.repository.ReservationRepository;
import com.example.flight.repository.VolRepository;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReservationService {

    private final VolRepository volRepository;
    private final ReservationRepository reservationRepository;
    private final ApplicationEventPublisher eventPublisher;


    @Transactional
    public Reservation reservePlace(ReservationRequest request) {
        UUID volUUID = UUID.fromString(request.getVolId());
        Vol vol = volRepository.findById(volUUID)
                .orElseThrow(() -> new VolNotFoundException("Vol non trouvé"));

        int placesDisponiblesAvant = vol.getPlacesDisponibles();

        log.info("Tentative de réservation. ID vol: {}, Places disponibles: {}, Places demandées: {}", volUUID, placesDisponiblesAvant, request.getNombrePlaces());

        int updated = volRepository.decrementPlacesDisponibles(volUUID, request.getNombrePlaces());
        if (updated == 0) {
            eventPublisher.publishEvent(new ReservationAuditEvent(
                    LocalDateTime.now(),
                    volUUID,
                    request.getPassager().getEmail(),
                    request.getNombrePlaces(),
                    placesDisponiblesAvant,
                    ReservationAuditEvent.Status.FAILED,
                    "Pas assez de places disponibles ou le vol a été modifié par un autre utilisateur."
            ));
            throw new PlacesInsuffisantesException("Pas assez de places disponibles ou le vol a été modifié par un autre utilisateur.");
        }

        Reservation reservation = new Reservation();
        reservation.setVolId(volUUID);
        reservation.setPassagerNom(request.getPassager().getNom());
        reservation.setPassagerEmail(request.getPassager().getEmail());
        reservation.setNombrePlaces(request.getNombrePlaces());
        reservation.setDateReservation(LocalDateTime.now());
        Reservation saved = reservationRepository.save(reservation);
        eventPublisher.publishEvent(new ReservationAuditEvent(
                LocalDateTime.now(),
                saved.getVolId(),
                saved.getPassagerEmail(),
                saved.getNombrePlaces(),
                placesDisponiblesAvant,
                ReservationAuditEvent.Status.SUCCESS,
                null
        ));

        return saved;
    }
    public Reservation getReservation(UUID reservationId) {
        return reservationRepository.findById(reservationId)
                .orElseThrow(() -> new RuntimeException("Réservation non trouvée pour l'id : " + reservationId));
    }

}
