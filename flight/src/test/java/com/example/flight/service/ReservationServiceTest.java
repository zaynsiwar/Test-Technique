package com.example.flight.service;

import com.example.flight.DTO.ReservationRequest;
import com.example.flight.exception.PlacesInsuffisantesException;
import com.example.flight.exception.VolNotFoundException;
import com.example.flight.DTO.Passager;
import com.example.flight.model.Reservation;
import com.example.flight.model.Vol;
import com.example.flight.repository.ReservationRepository;
import com.example.flight.repository.VolRepository;
import com.example.flight.event.ReservationAuditEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class ReservationServiceTest {

    @Mock
    private VolRepository volRepository;

    @Mock
    private ReservationRepository reservationRepository;

    // ✅ ReservationAuditService n'est plus utilisé directement par ReservationService
    // Il est maintenant appelé via les événements par ReservationAuditListener

    @Mock
    private ApplicationEventPublisher eventPublisher; // ✅ Mock ajouté pour éviter NullPointerException

    @InjectMocks
    private ReservationService reservationService;

    private UUID volId;
    private Vol vol;
    private ReservationRequest request;
    private Reservation mockReservation;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);

        volId = UUID.randomUUID();
        vol = new Vol();
        vol.setId(volId);
        vol.setPlacesDisponibles(10);

        Passager passager = new Passager();
        passager.setNom("Test");
        passager.setEmail("test@email.com");

        request = new ReservationRequest();
        request.setVolId(volId.toString());
        request.setNombrePlaces(2);
        request.setPassager(passager);

        // Mock de la réservation sauvegardée
        mockReservation = new Reservation();
        mockReservation.setId(UUID.randomUUID());
        mockReservation.setVolId(volId);
        mockReservation.setPassagerNom("Test");
        mockReservation.setPassagerEmail("test@email.com");
        mockReservation.setNombrePlaces(2);
    }

    @Test
    public void testSuccessfulReservation() {
        // Given
        when(volRepository.findById(volId)).thenReturn(Optional.of(vol));
        when(volRepository.decrementPlacesDisponibles(volId, 2)).thenReturn(1);
        when(reservationRepository.save(any(Reservation.class))).thenReturn(mockReservation);

        // When
        Reservation reservation = reservationService.reservePlace(request);

        // Then
        assertNotNull(reservation);
        assertEquals(volId, reservation.getVolId());
        assertEquals("test@email.com", reservation.getPassagerEmail());
        assertEquals(2, reservation.getNombrePlaces());

        // ✅ Vérifier que l'événement d'audit a été publié
        ArgumentCaptor<ReservationAuditEvent> eventCaptor = ArgumentCaptor.forClass(ReservationAuditEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        ReservationAuditEvent capturedEvent = eventCaptor.getValue();
        assertEquals(ReservationAuditEvent.Status.SUCCESS, capturedEvent.getStatut());
        assertEquals("test@email.com", capturedEvent.getEmailPassager());
        assertEquals(volId, capturedEvent.getVolId());
        assertEquals(2, capturedEvent.getPlacesDemandees());
        assertEquals(10, capturedEvent.getPlacesDisponiblesAvant());
        assertNull(capturedEvent.getMessageErreur());
    }

    @Test
    public void testReservationFailsDueToNoSeats() {
        // Given
        when(volRepository.findById(volId)).thenReturn(Optional.of(vol));
        when(volRepository.decrementPlacesDisponibles(volId, 2)).thenReturn(0); // Aucune ligne mise à jour

        // When & Then
        PlacesInsuffisantesException exception = assertThrows(
                PlacesInsuffisantesException.class,
                () -> reservationService.reservePlace(request)
        );

        assertEquals("Pas assez de places disponibles ou le vol a été modifié par un autre utilisateur.",
                exception.getMessage());

        // ✅ Vérifier que l'événement d'audit d'échec a été publié
        ArgumentCaptor<ReservationAuditEvent> eventCaptor = ArgumentCaptor.forClass(ReservationAuditEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        ReservationAuditEvent capturedEvent = eventCaptor.getValue();
        assertEquals(ReservationAuditEvent.Status.FAILED, capturedEvent.getStatut());
        assertEquals("test@email.com", capturedEvent.getEmailPassager());
        assertEquals(volId, capturedEvent.getVolId());
        assertEquals(2, capturedEvent.getPlacesDemandees());
        assertEquals(10, capturedEvent.getPlacesDisponiblesAvant());
        assertTrue(capturedEvent.getMessageErreur().contains("Pas assez de places disponibles"));

        // Vérifier que save n'a pas été appelé
        verify(reservationRepository, never()).save(any());
    }

    @Test
    public void testReservationFailsDueToVolNotFound() {
        // Given
        when(volRepository.findById(volId)).thenReturn(Optional.empty());

        // When & Then
        VolNotFoundException exception = assertThrows(
                VolNotFoundException.class,
                () -> reservationService.reservePlace(request)
        );

        assertEquals("Vol non trouvé", exception.getMessage());

        // ✅ Vérifier qu'aucun événement n'a été publié car on échoue avant
        verify(eventPublisher, never()).publishEvent(any());

        // Vérifier que les autres méthodes n'ont pas été appelées
        verify(volRepository, never()).decrementPlacesDisponibles(any(), anyInt());
        verify(reservationRepository, never()).save(any());
    }

    @Test
    public void testReservationFailsDueToTechnicalError() {
        // Given
        when(volRepository.findById(volId)).thenReturn(Optional.of(vol));
        when(volRepository.decrementPlacesDisponibles(volId, 2)).thenReturn(1);
        when(reservationRepository.save(any(Reservation.class)))
                .thenThrow(new RuntimeException("Erreur base de données"));

        // When & Then
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> reservationService.reservePlace(request)
        );

        // ✅ Vérifier le message d'exception réel
        assertEquals("Erreur base de données", exception.getMessage());

        // ✅ Dans ce cas, l'exception est levée AVANT la publication d'événement
        // donc aucun événement ne doit être publié
        verify(eventPublisher, never()).publishEvent(any());

        // Les autres méthodes ont bien été appelées avant l'échec
        verify(volRepository, times(1)).findById(volId);
        verify(volRepository, times(1)).decrementPlacesDisponibles(volId, 2);
        verify(reservationRepository, times(1)).save(any(Reservation.class));
    }

    @Test
    public void testGetReservationSuccess() {
        // Given
        UUID reservationId = UUID.randomUUID();
        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(mockReservation));

        // When
        Reservation result = reservationService.getReservation(reservationId);

        // Then
        assertNotNull(result);
        assertEquals(mockReservation.getId(), result.getId());
        verify(reservationRepository, times(1)).findById(reservationId);
    }

    @Test
    public void testGetReservationNotFound() {
        // Given
        UUID reservationId = UUID.randomUUID();
        when(reservationRepository.findById(reservationId)).thenReturn(Optional.empty());

        // When & Then
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> reservationService.getReservation(reservationId)
        );

        assertTrue(exception.getMessage().contains("Réservation non trouvée"));
        verify(reservationRepository, times(1)).findById(reservationId);
    }

    /**
     * ✅ Test spécifique pour vérifier la publication d'événements
     */
    @Test
    public void testEventPublishingOnSuccess() {
        // Given
        when(volRepository.findById(volId)).thenReturn(Optional.of(vol));
        when(volRepository.decrementPlacesDisponibles(volId, 2)).thenReturn(1);
        when(reservationRepository.save(any(Reservation.class))).thenReturn(mockReservation);

        // When
        reservationService.reservePlace(request);

        // Then - Vérifier les détails de l'événement publié avec ArgumentCaptor
        ArgumentCaptor<ReservationAuditEvent> eventCaptor = ArgumentCaptor.forClass(ReservationAuditEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        ReservationAuditEvent capturedEvent = eventCaptor.getValue();
        assertEquals(ReservationAuditEvent.Status.SUCCESS, capturedEvent.getStatut());
        assertEquals("test@email.com", capturedEvent.getEmailPassager());
        assertEquals(volId, capturedEvent.getVolId());
        assertEquals(2, capturedEvent.getPlacesDemandees());
        assertEquals(10, capturedEvent.getPlacesDisponiblesAvant());
        assertNull(capturedEvent.getMessageErreur());
    }

    /**
     * ✅ Test pour vérifier qu'un échec de publication d'événement n'interrompt pas le processus
     */
    @Test
    public void testEventPublishingFailureDoesNotBreakProcess() {
        // Given
        when(volRepository.findById(volId)).thenReturn(Optional.of(vol));
        when(volRepository.decrementPlacesDisponibles(volId, 2)).thenReturn(1);
        when(reservationRepository.save(any(Reservation.class))).thenReturn(mockReservation);

        // Simuler un échec de publication d'événement
        doThrow(new RuntimeException("Erreur événement")).when(eventPublisher).publishEvent(any());

        // When & Then - La réservation doit quand même réussir
        Reservation reservation = assertDoesNotThrow(() -> reservationService.reservePlace(request));

        assertNotNull(reservation);
        assertEquals(volId, reservation.getVolId());

        // Vérifier que l'événement a bien été tenté
        verify(eventPublisher, times(1)).publishEvent(any(ReservationAuditEvent.class));
    }

    /**
     * ✅ Test pour vérifier le comportement avec une requête nulle
     */
    @Test
    public void testReservationWithNullRequest() {
        // When & Then
        assertThrows(NullPointerException.class, () -> reservationService.reservePlace(null));

        // Vérifier qu'aucune interaction n'a eu lieu
        verifyNoInteractions(volRepository, reservationRepository, eventPublisher);
    }

    /**
     * ✅ Test alternatif si votre service gère les exceptions techniques avec événements
     * (Décommentez si votre ReservationService publie des événements même en cas d'exception technique)
     */
    /*
    @Test
    public void testReservationTechnicalErrorWithEventPublishing() {
        // Given - Service qui gère les exceptions et publie des événements d'audit
        when(volRepository.findById(volId)).thenReturn(Optional.of(vol));
        when(volRepository.decrementPlacesDisponibles(volId, 2)).thenReturn(1);
        when(reservationRepository.save(any(Reservation.class)))
                .thenThrow(new RuntimeException("Erreur base de données"));

        // When & Then
        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> reservationService.reservePlace(request)
        );

        // Vérifier que l'événement d'échec a été publié malgré l'exception
        ArgumentCaptor<ReservationAuditEvent> eventCaptor = ArgumentCaptor.forClass(ReservationAuditEvent.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());

        ReservationAuditEvent capturedEvent = eventCaptor.getValue();
        assertEquals(ReservationAuditEvent.Status.FAILED, capturedEvent.getStatut());
        assertTrue(capturedEvent.getMessageErreur().contains("Erreur technique"));
    }
    */
}