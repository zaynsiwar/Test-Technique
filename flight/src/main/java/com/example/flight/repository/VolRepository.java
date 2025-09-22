package com.example.flight.repository;

import com.example.flight.model.Vol;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface VolRepository extends CrudRepository<Vol, UUID> {
    @Query("SELECT v FROM Vol v WHERE " +
            "(:villeDepart IS NULL OR LOWER(v.villeDepart) = LOWER(:villeDepart)) " +
            "AND (:villeArrivee IS NULL OR LOWER(v.villeArrivee) = LOWER(:villeArrivee)) " +
            "AND (:dateDepart IS NULL OR v.dateDepart >= :dateDepart) " +
            "AND (:dateArrivee IS NULL OR v.dateDepart <= :dateArrivee) " +
            "AND (:prixMin IS NULL OR v.prix >= :prixMin) " +
            "AND (:prixMax IS NULL OR v.prix <= :prixMax) " +
            "AND (:dureeMin IS NULL OR v.tempsTrajet >= :dureeMin) " +
            "AND (:dureeMax IS NULL OR v.tempsTrajet <= :dureeMax) " +
            "ORDER BY CASE WHEN :tri = 'prix' THEN v.prix END ASC, " +
            "CASE WHEN :tri = 'duree' THEN v.tempsTrajet END ASC, " +
            "CASE WHEN :tri = 'tempsTrajet' THEN v.tempsTrajet END ASC, " +
            "CASE WHEN :tri = 'dateDepart' THEN v.dateDepart END ASC")
    List<Vol> findVolsByCriteriaAdvanced(@Param("villeDepart") String villeDepart,
                                         @Param("villeArrivee") String villeArrivee,
                                         @Param("dateDepart") LocalDateTime dateDepart,
                                         @Param("dateArrivee") LocalDateTime dateArrivee,
                                         @Param("prixMin") Double prixMin,
                                         @Param("prixMax") Double prixMax,
                                         @Param("dureeMin") Integer dureeMin,
                                         @Param("dureeMax") Integer dureeMax,
                                         @Param("tri") String tri);

    @Modifying
    @Query(value = "UPDATE vols SET places_disponibles = places_disponibles - :nbPlaces WHERE id = :volId AND places_disponibles >= :nbPlaces", nativeQuery = true)
    int decrementPlacesDisponibles(@Param("volId") UUID volId, @Param("nbPlaces") int nbPlaces);

    List<Vol> findAll();
}