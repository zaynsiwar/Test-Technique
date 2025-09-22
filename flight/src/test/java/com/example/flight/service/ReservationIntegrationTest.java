package com.example.flight.service;

import com.example.flight.DTO.Passager;
import com.example.flight.DTO.ReservationRequest;
import com.example.flight.DTO.VolRequest;
import com.example.flight.model.Vol;
import com.example.flight.repository.VolRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@Slf4j
public class ReservationIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private VolRepository volRepository;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private UUID volId;

    @BeforeEach
    void setup() throws Exception {
        log.info("🚀 Setup : création d’un vol");

        VolRequest volRequest = new VolRequest();
        volRequest.setVilleDepart("Paris");
        volRequest.setVilleArrivee("Rome");
        volRequest.setDateDepart(LocalDateTime.now().plusDays(1));
        volRequest.setDateArrivee(LocalDateTime.now().plusDays(1).plusHours(2));
        volRequest.setTempsTrajet(120);
        volRequest.setPrix(120.0);
        volRequest.setCapacite(10);

        // Création d’une liste de VolRequest car l’API attend une liste
        List<VolRequest> volRequests = List.of(volRequest);

        // Envoi POST pour créer le vol
        ResponseEntity<String> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/vols",
                volRequests,
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        List<Vol> createdVols = objectMapper.readValue(response.getBody(), new TypeReference<List<Vol>>() {});
        assertThat(createdVols).hasSize(1);
        volId = createdVols.get(0).getId();

        log.info("✅ Vol créé avec ID {}", volId);
    }

    @Test
    void testReservationFlow_SuccessThenOverbooking() throws Exception {
        // Réservation valide : 3 places
        ReservationRequest validRequest = new ReservationRequest();
        validRequest.setVolId(volId.toString());
        validRequest.setNombrePlaces(3);
        validRequest.setPassager(new Passager("Alice", "alice@example.com"));

        ResponseEntity<String> successResponse = restTemplate.postForEntity(
                "http://localhost:" + port + "/api/reservations",
                validRequest,
                String.class
        );
        assertThat(successResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Vérification que les places sont décrémentées
        Vol updatedVol = volRepository.findById(volId).orElseThrow();
        assertThat(updatedVol.getPlacesDisponibles()).isEqualTo(7);

        // Sur-réservation : 20 places (plus que la dispo)
        ReservationRequest overbookRequest = new ReservationRequest();
        overbookRequest.setVolId(volId.toString());
        overbookRequest.setNombrePlaces(20);
        overbookRequest.setPassager(new Passager("Bob", "bob@example.com"));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<ReservationRequest> requestEntity = new HttpEntity<>(overbookRequest, headers);

        // Utilisation de exchange pour intercepter la 400 sans exception
        ResponseEntity<String> errorResponse = restTemplate.exchange(
                "http://localhost:" + port + "/api/reservations",
                HttpMethod.POST,
                requestEntity,
                String.class
        );

        assertThat(errorResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(errorResponse.getBody()).contains("Pas assez de places disponibles");

        // Vérification que les places sont toujours 7 (inchangées)
        Vol finalVol = volRepository.findById(volId).orElseThrow();
        assertThat(finalVol.getPlacesDisponibles()).isEqualTo(7);
    }
}
