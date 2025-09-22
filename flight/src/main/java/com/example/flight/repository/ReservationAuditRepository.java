package com.example.flight.repository;

import com.example.flight.model.ReservationAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservationAuditRepository extends JpaRepository<ReservationAudit, Long> {
    List<ReservationAudit> findByStatutAndTimestampAfter(String statut, LocalDateTime timestamp);

    long countByEmailPassagerAndStatut(String emailPassager, String statut);

    List<ReservationAudit> findByEmailPassagerOrderByTimestampDesc(String emailPassager);

    @Query("SELECT r FROM ReservationAudit r WHERE r.volId = :volId ORDER BY r.timestamp DESC")
    List<ReservationAudit> findByVolIdOrderByTimestampDesc(@Param("volId") java.util.UUID volId);

    // ✅ Statistiques utiles
    @Query("SELECT r.statut, COUNT(r) FROM ReservationAudit r WHERE r.timestamp >= :since GROUP BY r.statut")
    List<Object[]> getAuditStatsSince(@Param("since") LocalDateTime since);
}