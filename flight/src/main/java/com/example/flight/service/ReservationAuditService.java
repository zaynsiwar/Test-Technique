package com.example.flight.service;

import com.example.flight.model.ReservationAudit;
import com.example.flight.repository.ReservationAuditRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;
@Service
@Slf4j
public class ReservationAuditService {
    private final ReservationAuditRepository auditRepository;

    public ReservationAuditService(ReservationAuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logSuccess(UUID volId, String emailPassager, Integer placesDemandees, Integer placesDisponiblesAvant) {
        try {
            ReservationAudit audit = createAudit(volId, emailPassager, placesDemandees, placesDisponiblesAvant, "SUCCESS", null);
            auditRepository.save(audit);
            log.debug(" Audit SUCCESS enregistré pour {}", emailPassager);
        } catch (Exception e) {
            log.error(" Échec de l'audit SUCCESS pour {} : ", emailPassager, e);
            throw e; // Retry sera déclenché
        }
    }

    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logFailure(UUID volId, String emailPassager, Integer placesDemandees, Integer placesDisponiblesAvant, String messageErreur) {
        try {
            ReservationAudit audit = createAudit(volId, emailPassager, placesDemandees, placesDisponiblesAvant, "FAILED", messageErreur);
            auditRepository.save(audit);
            log.debug("Audit FAILED enregistré pour {}", emailPassager);
        } catch (Exception e) {
            log.error("Échec de l'audit FAILED pour {} : ", emailPassager, e);
            throw e;
        }
    }

    private ReservationAudit createAudit(UUID volId, String emailPassager, Integer placesDemandees,
                                         Integer placesDisponiblesAvant, String statut, String messageErreur) {
        ReservationAudit audit = new ReservationAudit();
        audit.setVolId(volId);
        audit.setEmailPassager(emailPassager);
        audit.setPlacesDemandees(placesDemandees);
        audit.setPlacesDisponiblesAvant(placesDisponiblesAvant);
        audit.setStatut(statut);
        audit.setMessageErreur(messageErreur);
        audit.setTimestamp(LocalDateTime.now());
        return audit;
    }
}