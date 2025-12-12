package ru.sergey310872.webjavaapp.unit_tests.service;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.sergey310872.webjavaapp.service.DatabaseHealthcheck;

import java.lang.reflect.Field;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("DatabaseHealthcheck Integration Tests")
class DatabaseHealthcheckTest {

    @Mock
    private HikariDataSource dataSourceHikari;

    @Mock
    private HikariPoolMXBean hikariPoolMXBean;

    private DatabaseHealthcheck databaseHealthcheck;
    private ScheduledExecutorService testExecutor;

    @BeforeEach
    void setUp() throws Exception {
        when(dataSourceHikari.getHikariPoolMXBean()).thenReturn(hikariPoolMXBean);

        testExecutor = Executors.newSingleThreadScheduledExecutor();
        databaseHealthcheck = new DatabaseHealthcheck(dataSourceHikari);

        Field executorField = DatabaseHealthcheck.class.getDeclaredField("executor");
        executorField.setAccessible(true);
        executorField.set(databaseHealthcheck, testExecutor);

        databaseHealthcheck.setLastCheckTime(LocalDateTime.now().minusMinutes(1));
    }

    @AfterEach
    void tearDown() {
        testExecutor.shutdownNow();
        try {
            if (!testExecutor.awaitTermination(1, TimeUnit.SECONDS)) {
                testExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            testExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    @Test
    @DisplayName("Обнаружение потери соединения с БД.")
    void shouldDetectDatabaseConnectionLoss() {
        // Given
        when(hikariPoolMXBean.getTotalConnections()).thenReturn(0);

        // When
        triggerHealthCheck();

        // Then
        await().atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(databaseHealthcheck.isDatabaseAvailable()).isFalse()
                );
    }

    @Test
    @DisplayName("Обнаруживаем восстановленное подключение.")
    void shouldDetectDatabaseConnectionRecovery() {
        // Given
        when(hikariPoolMXBean.getTotalConnections())
                .thenReturn(0)  // First check: no connections
                .thenReturn(5); // Second check: connections restored

        // When (loss)
        triggerHealthCheck();

        // Then
        await().atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(databaseHealthcheck.isDatabaseAvailable()).isFalse()
                );

        // When (recovery)
        triggerHealthCheck();

        // Then
        await().atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(databaseHealthcheck.isDatabaseAvailable()).isTrue()
                );
    }

    @Test
    @DisplayName("Проверяем изменение времени последней проверки.")
    void shouldUpdateLastCheckTime() {
        // Given
        LocalDateTime initialTime = databaseHealthcheck.getLastCheckTime();
        when(hikariPoolMXBean.getTotalConnections()).thenReturn(5);

        // When
        triggerHealthCheck();

        // Then
        await().atMost(2, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    LocalDateTime newTime = databaseHealthcheck.getLastCheckTime();
                    assertThat(newTime).isAfter(initialTime);
                });
    }

//    @Test
//    @DisplayName("Should handle concurrent health checks")
//    void shouldHandleConcurrentHealthChecks() throws InterruptedException {
//        // Arrange
//        CountDownLatch startLatch = new CountDownLatch(1);
//        CountDownLatch endLatch = new CountDownLatch(10);
//
//        when(hikariPoolMXBean.getTotalConnections()).thenReturn(5);
//
//        // Act - trigger multiple concurrent checks
//        for (int i = 0; i < 10; i++) {
//            new Thread(() -> {
//                try {
//                    startLatch.await();
//                    triggerHealthCheck();
//                } catch (InterruptedException e) {
//                    Thread.currentThread().interrupt();
//                } finally {
//                    endLatch.countDown();
//                }
//            }).start();
//        }
//
//        startLatch.countDown();
//        endLatch.await(5, TimeUnit.SECONDS);
//
//        // Assert - should remain available and not crash
//        assertThat(databaseHealthcheck.isDatabaseAvailable()).isTrue();
//    }

//    @Test
//    @DisplayName("Should handle exceptions in health check gracefully")
//    void shouldHandleExceptionsInHealthCheck() {
//        // Arrange
//        when(hikariPoolMXBean.getTotalConnections())
//                .thenThrow(new RuntimeException("Connection pool error"))
//                .thenReturn(5);
//
//        // Act
//        triggerHealthCheck(); // This will throw exception
//
//        // Should handle exception and keep previous state
//        assertThat(databaseHealthcheck.isDatabaseAvailable()).isTrue();
//
//        // Next check should work normally
//        triggerHealthCheck();
//        assertThat(databaseHealthcheck.isDatabaseAvailable()).isTrue();
//    }

//    @Test
//    @DisplayName("Should have appropriate health check interval")
//    void shouldHaveAppropriateHealthCheckInterval() {
//        // Using reflection to verify constants
//        Integer healthCheckPeriod = (Integer) ReflectionTestUtils
//                .getField(DatabaseHealthcheck.class, "HEALTH_CHECK_PERIOD");
//
//        assertThat(healthCheckPeriod)
//                .isNotNull()
//                .isEqualTo(5)
//                .as("Health check period should be 5 seconds as configured");
//    }

//    @Test
//    @DisplayName("Should handle database partial connectivity")
//    void shouldHandlePartialConnectivity() {
//        // Simulate fluctuating connections
//        when(hikariPoolMXBean.getTotalConnections())
//                .thenReturn(1)  // Low but present
//                .thenReturn(0)  // Lost
//                .thenReturn(2)  // Restored
//                .thenReturn(1); // Fluctuating
//
//        // Multiple checks
//        for (int i = 0; i < 4; i++) {
//            triggerHealthCheck();
//            try {
//                Thread.sleep(100);
//            } catch (InterruptedException e) {
//                Thread.currentThread().interrupt();
//            }
//        }
//
//        // Final state should reflect last check
//        await().atMost(3, TimeUnit.SECONDS)
//                .pollDelay(100, TimeUnit.MILLISECONDS)
//                .untilAsserted(() ->
//                        assertThat(databaseHealthcheck.isDatabaseAvailable()).isTrue()
//                );
//    }

    @Test
    @DisplayName("Устойчивость к быстрым изменениям состояния.")
    void shouldBeResilientToRapidStateChanges() {
        when(hikariPoolMXBean.getTotalConnections())
                .thenReturn(5).thenReturn(0).thenReturn(5).thenReturn(0).thenReturn(5);

        for (int i = 0; i < 5; i++) {
            triggerHealthCheck();
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        await().atMost(3, TimeUnit.SECONDS)
                .untilAsserted(() ->
                        assertThat(databaseHealthcheck.isDatabaseAvailable()).isTrue()
                );
    }


    private void triggerHealthCheck() {
        // Симуляция health check
        testExecutor.schedule(() -> {
            try {
                int connections = dataSourceHikari.getHikariPoolMXBean().getTotalConnections();
                if (connections == 0) {
                    databaseHealthcheck.handleDatabaseUnavailable();
                } else {
                    databaseHealthcheck.setDatabaseAvailable(true);
                }
                databaseHealthcheck.setLastCheckTime(LocalDateTime.now());
            } catch (Exception e) {
                System.out.println(e.getMessage());;
            }
        }, 0, TimeUnit.MILLISECONDS);
    }
}