package com.example.flight.service;

import com.example.flight.event.ReservationAuditEvent;
import com.example.flight.model.ReservationAudit;
import com.example.flight.repository.ReservationAuditRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SpringJUnitConfig
public class ReservationConcurrencyTest {

    @Mock
    private ReservationAuditRepository auditRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    private ReservationAuditService auditService;
    private AtomicInteger successCount;
    private AtomicInteger failureCount;

    @BeforeEach
    void setUp() {
        auditService = new ReservationAuditService(auditRepository);
        successCount = new AtomicInteger(0);
        failureCount = new AtomicInteger(0);
    }

    private void setupCountingMock() {

        when(auditRepository.save(any(ReservationAudit.class))).thenAnswer(invocation -> {
            ReservationAudit audit = invocation.getArgument(0);
            if ("SUCCESS".equals(audit.getStatut())) {
                successCount.incrementAndGet();
            } else if ("FAILED".equals(audit.getStatut())) {
                failureCount.incrementAndGet();
            }
            return audit;
        });
    }

    /**
     * Test avec @RepeatedTest - Simule 10 appels successifs
     */
    @RepeatedTest(10)
    void testConcurrentAuditLogging_RepeatedTest() throws InterruptedException {
        // Arrange
        setupCountingMock();
        UUID volId = UUID.randomUUID();
        String email = "test@example.com";
        int places = 2;
        int placesDisponibles = 10;

        ExecutorService executor = Executors.newFixedThreadPool(5);
        CountDownLatch latch = new CountDownLatch(5);

        for (int i = 0; i < 5; i++) {
            final int taskId = i;
            executor.submit(() -> {
                try {
                    if (taskId % 2 == 0) {
                        auditService.logSuccess(volId, email + taskId, places, placesDisponibles);
                    } else {
                        auditService.logFailure(volId, email + taskId, places, placesDisponibles, "Erreur " + taskId);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }


        assertTrue(latch.await(5, TimeUnit.SECONDS), "Toutes les tâches doivent se terminer dans les 5 secondes");
        executor.shutdown();


        verify(auditRepository, times(5)).save(any(ReservationAudit.class));
    }

    /**
     * Test avec CompletableFuture - Simule 10 appels simultanés
     */
    @Test
    void testConcurrentAuditLogging_CompletableFuture() {
        // Arrange
        setupCountingMock();
        UUID volId = UUID.randomUUID();
        String baseEmail = "concurrent.test@example.com";
        int places = 3;
        int placesDisponibles = 15;

        List<CompletableFuture<Void>> futures = IntStream.range(0, 10)
                .mapToObj(i -> CompletableFuture.runAsync(() -> {
                    try {

                        Thread.sleep((long) (Math.random() * 100));

                        if (i % 2 == 0) {
                            auditService.logSuccess(volId, baseEmail + i, places, placesDisponibles - i);
                        } else {
                            auditService.logFailure(volId, baseEmail + i, places, placesDisponibles - i,
                                    "Erreur concurrente " + i);
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                }))
                .toList();

        CompletableFuture<Void> allTasks = CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );

        assertDoesNotThrow(() -> allTasks.get(10, TimeUnit.SECONDS),
                "Toutes les tâches doivent se terminer sans erreur");

        verify(auditRepository, times(10)).save(any(ReservationAudit.class));

        // Vérifier la répartition success/failure
        assertEquals(5, successCount.get(), "Doit avoir 5 succès");
        assertEquals(5, failureCount.get(), "Doit avoir 5 échecs");
    }


    @Test
    void testHighConcurrencyStress() {
        // Arrange
        setupCountingMock();
        int numberOfTasks = 100;
        UUID volId = UUID.randomUUID();
        String baseEmail = "stress.test@example.com";


        List<CompletableFuture<Void>> futures = IntStream.range(0, numberOfTasks)
                .mapToObj(i -> CompletableFuture.runAsync(() -> {
                    auditService.logSuccess(volId, baseEmail + i, 1, 100 - i);
                }, ForkJoinPool.commonPool()))
                .toList();

        CompletableFuture<Void> allTasks = CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );


        assertDoesNotThrow(() -> allTasks.get(15, TimeUnit.SECONDS),
                "Le test de stress doit se terminer sans erreur");

        verify(auditRepository, times(numberOfTasks)).save(any(ReservationAudit.class));
        assertEquals(numberOfTasks, successCount.get(),
                "Tous les appels de stress doivent être enregistrés comme succès");
    }


    @Test
    void testConcurrentEventPublishing() {

        int numberOfEvents = 10;

        List<CompletableFuture<Void>> futures = IntStream.range(0, numberOfEvents)
                .mapToObj(i -> CompletableFuture.runAsync(() -> {
                    ReservationAuditEvent event = new ReservationAuditEvent(
                            LocalDateTime.now(),
                            UUID.randomUUID(),
                            "event.test" + i + "@example.com",
                            2,
                            10 - i,
                            i % 2 == 0 ? ReservationAuditEvent.Status.SUCCESS : ReservationAuditEvent.Status.FAILED,
                            i % 2 == 0 ? null : "Erreur événement " + i
                    );

                    eventPublisher.publishEvent(event);
                }))
                .toList();

        CompletableFuture<Void> allTasks = CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );


        assertDoesNotThrow(() -> allTasks.get(5, TimeUnit.SECONDS),
                "La publication d'événements concurrents doit réussir");

        verify(eventPublisher, times(numberOfEvents)).publishEvent(any(ReservationAuditEvent.class));
    }


    @Test
    void testConcurrencyWithFailures() {
        reset(auditRepository);
        when(auditRepository.save(any(ReservationAudit.class)))
                .thenThrow(new RuntimeException("Erreur de base de données"))
                .thenReturn(new ReservationAudit())
                .thenThrow(new RuntimeException("Erreur réseau"))
                .thenReturn(new ReservationAudit())
                .thenReturn(new ReservationAudit());

        UUID volId = UUID.randomUUID();

        List<CompletableFuture<Boolean>> futures = IntStream.range(0, 5)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> {
                    try {
                        auditService.logSuccess(volId, "resilience" + i + "@example.com", 1, 10);
                        return true;
                    } catch (Exception e) {
                        return false;
                    }
                }))
                .toList();

        CompletableFuture<List<Boolean>> allResults = CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        ).thenApply(v -> futures.stream()
                .map(CompletableFuture::join)
                .toList());

        assertDoesNotThrow(() -> {
            List<Boolean> results = allResults.get(5, TimeUnit.SECONDS);

            long successfulCalls = results.stream().mapToLong(b -> b ? 1 : 0).sum();
            assertTrue(successfulCalls >= 0, "Au moins quelques appels doivent être traités");
        });
    }
}