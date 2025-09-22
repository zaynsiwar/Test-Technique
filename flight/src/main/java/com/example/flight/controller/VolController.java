package com.example.flight.controller;

import com.example.flight.DTO.VolRequest;
import com.example.flight.model.Vol;
import com.example.flight.repository.VolRepository;
import com.example.flight.service.VolService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/vols")
@RequiredArgsConstructor
@Slf4j
public class VolController {
    private final VolService volService;
    private final VolRepository volRepository;

    @PostMapping
    public ResponseEntity<?> createVols(@Valid @RequestBody List<VolRequest> requests) {
        log.info("📦 Réception d'une demande de création de {} vols", requests.size());

        try {

            log.debug("📋 Données reçues : {}", requests);

            List<Vol> createdVols = requests.stream()
                    .map(volService::addVol)
                    .toList();

            log.info("✅ {} vols créés avec succès", createdVols.size());
            return ResponseEntity.ok(createdVols);

        } catch (IllegalArgumentException e) {
            log.error("❌ Erreur de validation dans un des vols : {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body("Erreur de validation : " + e.getMessage());

        } catch (Exception e) {
            log.error("❌ Erreur interne lors de la création des vols : {}", e.getMessage(), e);
            return ResponseEntity.status(500).body("Erreur interne serveur.");
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Vol> getVol(@PathVariable String id) {
        UUID volId = UUID.fromString(id);
        Vol vol = volRepository.findById(volId)
                .orElseThrow(() -> new RuntimeException("Vol non trouvé: " + id));
        return ResponseEntity.ok(vol);
    }


    @GetMapping
    public List<Vol> getAdvancedFilteredVols(
            @RequestParam(required = false) String villeDepart,
            @RequestParam(required = false) String villeArrivee,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime dateDepart,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss") LocalDateTime dateArrivee,
            @RequestParam(required = false) String tri,
            @RequestParam(required = false) Double prixMin,
            @RequestParam(required = false) Double prixMax,
            @RequestParam(required = false) Integer dureeMin,
            @RequestParam(required = false) Integer dureeMax) {

        log.debug(" Filtres avancés reçus - prix: {}-{} €, durée: {}-{} min",
                prixMin, prixMax, dureeMin, dureeMax);

        return volService.getVolsByCriteriaAdvanced(villeDepart, villeArrivee, dateDepart, dateArrivee,
                tri, prixMin, prixMax, dureeMin, dureeMax);
    }

}