package com.example.flight.config;

import com.example.flight.event.ReservationAuditEvent;
import com.example.flight.model.ReservationAudit;
import com.example.flight.repository.ReservationAuditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReservationAuditListener {

        private final ReservationAuditRepository auditRepository;

        @Async
        @EventListener
        public void handleAuditEvent(ReservationAuditEvent event) {
            try {
                log.info("🔍 Audit Event reçu : {} (statut: {})",
                        event.getEmailPassager(), event.getStatut());

                ReservationAudit audit = new ReservationAudit();
                audit.setTimestamp(event.getTimestamp());
                audit.setVolId(event.getVolId());
                audit.setEmailPassager(event.getEmailPassager());
                audit.setPlacesDemandees(event.getPlacesDemandees());
                audit.setPlacesDisponiblesAvant(event.getPlacesDisponiblesAvant());
                audit.setStatut(event.getStatut().name());
                audit.setMessageErreur(event.getMessageErreur());

                auditRepository.save(audit);

                log.info("✅ Audit enregistré (ID: {}, statut: {}) pour {}",
                        audit.getId(), event.getStatut(), event.getEmailPassager());

            } catch (Exception e) {
                log.error("❌ Erreur lors de la sauvegarde de l'audit pour {} : ",
                        event.getEmailPassager(), e);

            }
        }
    }