package com.example.flight.service;

import com.example.flight.DTO.VolRequest;
import com.example.flight.exception.VolNotFoundException;
import com.example.flight.model.Vol;
import com.example.flight.repository.VolRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class VolService {

    private final VolRepository volRepository;

    @Cacheable(value = "availableSeats", key = "#volId")
    public int getAvailableSeats(UUID volId) {
        Vol vol = volRepository.findById(volId)
                .orElseThrow(() -> new VolNotFoundException("Vol non trouvé"));
        return vol.getPlacesDisponibles();
    }

    @CacheEvict(value = "availableSeats", key = "#volId")
    public void invalidateAvailableSeatsCache(UUID volId) {

    }

    public List<Vol> getVolsByCriteria(
            String villeDepart,
            String villeArrivee,
            LocalDateTime dateDepart,
            LocalDateTime dateArrivee,
            String tri) {
        return getVolsByCriteriaAdvanced(villeDepart, villeArrivee, dateDepart, dateArrivee,
                tri, null, null, null, null);
    }

    public List<Vol> getVolsByCriteriaAdvanced(
            String villeDepart,
            String villeArrivee,
            LocalDateTime dateDepart,
            LocalDateTime dateArrivee,
            String tri,
            Double prixMin,
            Double prixMax,
            Integer dureeMin,
            Integer dureeMax) {

        log.debug("🔍 Recherche avancée de vols avec critères: villeDepart={}, villeArrivee={}, dateDepart={}, " +
                        "dateArrivee={}, tri={}, prixMin={}, prixMax={}, dureeMin={}min, dureeMax={}min",
                villeDepart, villeArrivee, dateDepart, dateArrivee, tri,
                prixMin, prixMax, dureeMin, dureeMax);

        String cleanVilleDepart = (villeDepart != null && !villeDepart.trim().isEmpty()) ? villeDepart.trim() : null;
        String cleanVilleArrivee = (villeArrivee != null && !villeArrivee.trim().isEmpty()) ? villeArrivee.trim() : null;
        LocalDateTime startOfDay = null;
        LocalDateTime endOfDay = null;

        if (dateDepart != null) {
            startOfDay = dateDepart.toLocalDate().atStartOfDay();
            endOfDay = dateDepart.toLocalDate().atTime(23, 59, 59);
        }

        if (prixMin != null && prixMax != null && prixMin > prixMax) {
            log.warn("Prix minimum ({}) supérieur au prix maximum ({}), échange des valeurs", prixMin, prixMax);
            Double temp = prixMin;
            prixMin = prixMax;
            prixMax = temp;
        }

        if (dureeMin != null && dureeMax != null && dureeMin > dureeMax) {
            log.warn(" Durée minimum ({}min) supérieure à la durée maximum ({}min), échange des valeurs",
                    dureeMin, dureeMax);
            Integer temp = dureeMin;
            dureeMin = dureeMax;
            dureeMax = temp;
        }

        List<Vol> vols = volRepository.findVolsByCriteriaAdvanced(
                cleanVilleDepart, cleanVilleArrivee,
                startOfDay, endOfDay,
                prixMin, prixMax,
                dureeMin, dureeMax,
                tri);

        log.info(" {} vols trouvés après filtrage avancé", vols.size());


        if (prixMin != null || prixMax != null) {
            log.debug(" Filtrage par prix: {} € - {} €",
                    prixMin != null ? prixMin : "min", prixMax != null ? prixMax : "max");
        }
        if (dureeMin != null || dureeMax != null) {
            log.debug(" Filtrage par durée: {} min - {} min",
                    dureeMin != null ? dureeMin : "min",
                    dureeMax != null ? dureeMax : "max");
        }

        return vols;
    }
    public Vol addVol(VolRequest request) {
        log.info(" Ajout d'un vol dans la base de données");
        log.debug("Détails de la requête: villeDepart={}, villeArrivee={}, dateDepart={}, prix={}",
                request.getVilleDepart(), request.getVilleArrivee(), request.getDateDepart(), request.getPrix());

        try {
            validateVol(request);
            Vol vol = createVolFromRequest(request);

            log.debug("Tentative de sauvegarde du vol: {}", vol);
            Vol savedVol = volRepository.save(vol);

            if (savedVol == null) {
                throw new RuntimeException("Le repository a retourné null lors de la sauvegarde");
            }

            log.info("Vol sauvegardé avec succès: ID = {}", savedVol.getId());
            return savedVol;
        } catch (IllegalArgumentException e) {
            log.error(" Erreur de validation: {}", e.getMessage());
            throw e; // Re-lancer l'exception de validation
        } catch (Exception e) {
            log.error(" Erreur lors de l'ajout du vol: {}", e.getMessage(), e);
            throw new RuntimeException("Erreur lors de l'ajout du vol: " + e.getMessage(), e);
        }
    }

    public List<Vol> getAllVols() {
        log.debug("🔍 Récupération de tous les vols depuis la base");
        return volRepository.findAll();
    }

    private Vol createVolFromRequest(VolRequest request) {
        log.debug("Création d'un objet Vol depuis VolRequest");

        Vol vol = new Vol();
        vol.setVilleDepart(request.getVilleDepart());
        vol.setVilleArrivee(request.getVilleArrivee());
        vol.setDateDepart(request.getDateDepart());
        vol.setDateArrivee(request.getDateArrivee());
        vol.setTempsTrajet(request.getTempsTrajet());
        vol.setPrix(request.getPrix());
        vol.setCapacite(request.getCapacite());
        vol.setPlacesDisponibles(request.getCapacite());

        log.debug(" Vol créé: villeDepart={}, villeArrivee={}, prix={}, capacite={}",
                vol.getVilleDepart(), vol.getVilleArrivee(), vol.getPrix(), vol.getCapacite());

        return vol;
    }

    private void validateVol(VolRequest request) {
        if (request.getPrix() <= 0) {
            throw new IllegalArgumentException("Le prix doit être positif");
        }
        if (request.getCapacite() <= 0) {
            throw new IllegalArgumentException("La capacité doit être positive");
        }
        if (request.getTempsTrajet() <= 0) {
            throw new IllegalArgumentException("Le temps de trajet doit être positif");
        }
        if (request.getDateDepart() != null && request.getDateArrivee() != null
                && request.getDateDepart().isAfter(request.getDateArrivee())) {
            throw new IllegalArgumentException("La date de départ ne peut pas être après la date d'arrivée");
        }
    }
}