package ru.sergey310872.webjavaapp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;
import ru.sergey310872.webjavaapp.service.DatabaseHealthcheck;
import ru.sergey310872.webjavaapp.service.RecordService;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecordService Performance and Load Tests")
class RecordServicePerformanceTestIT {

    @Mock
    private TimestampRepository timestampRepository;

    @Mock
    private DatabaseHealthcheck databaseHealthcheck;

    @InjectMocks
    private RecordService recordService;

    private List<TimePointEntity> largeDataset;

    @BeforeEach
    void setUp() {
        largeDataset = new ArrayList<>();
        for (int i = 0; i < 10000; i++) {
            largeDataset.add(new TimePointEntity(Instant.now().plusSeconds(i)));
        }

        when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
        when(timestampRepository.findAll()).thenReturn(largeDataset);
    }

    @RepeatedTest(10)
    @DisplayName("Should maintain consistent performance under load")
    void shouldMaintainConsistentPerformanceUnderLoad() {
        // Arrange
        int iterations = 100;
        long totalDuration = 0;
        long maxDuration = 0;
        long minDuration = Long.MAX_VALUE;

        // Act
        for (int i = 0; i < iterations; i++) {
            long startTime = System.nanoTime();
            List<TimePointDto> result = recordService.getTimePoints();
            long duration = System.nanoTime() - startTime;

            totalDuration += duration;
            maxDuration = Math.max(maxDuration, duration);
            minDuration = Math.min(minDuration, duration);

            assertThat(result).hasSize(10000);
        }

        long avgDuration = totalDuration / iterations;

        // Assert
        System.out.printf("Performance stats: Avg=%.2fms, Min=%.2fms, Max=%.2fms%n",
                avgDuration / 1_000_000.0,
                minDuration / 1_000_000.0,
                maxDuration / 1_000_000.0);

        assertThat(avgDuration / 1_000_000.0)
                .as("Average response time should be under 50ms")
                .isLessThan(50);

        assertThat(maxDuration / 1_000_000.0)
                .as("Maximum response time should be under 100ms")
                .isLessThan(100);
    }

    @Test
    @DisplayName("Should handle high concurrent load")
    void shouldHandleHighConcurrentLoad() throws Exception {
        // Arrange
        int threadCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger failureCount = new AtomicInteger();

        // Act
        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    recordService.getTimePoints();
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        long startTime = System.nanoTime();
        startLatch.countDown();
        endLatch.await(5, TimeUnit.SECONDS);
        long totalDuration = System.nanoTime() - startTime;

        executor.shutdown();

        // Assert
        assertThat(successCount.get()).isEqualTo(threadCount);
        assertThat(failureCount.get()).isZero();

        double requestsPerSecond = threadCount / (totalDuration / 1_000_000_000.0);
        System.out.printf("Throughput: %.2f requests/second%n", requestsPerSecond);

        assertThat(requestsPerSecond)
                .as("Should handle at least 1000 requests/second")
                .isGreaterThan(1000);
    }

    @Test
    @DisplayName("Should not leak memory under sustained load")
    void shouldNotLeakMemoryUnderSustainedLoad() throws Exception {
        // Arrange
        Runtime runtime = Runtime.getRuntime();
        int iterations = 1000;

        // Force GC and get baseline
        System.gc();
        Thread.sleep(100);
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();

        // Act - sustained load
        for (int i = 0; i < iterations; i++) {
            recordService.getTimePoints();
            if (i % 100 == 0) {
                System.gc(); // Help GC along
            }
        }

        // Force GC and measure final memory
        System.gc();
        Thread.sleep(100);
        long finalMemory = runtime.totalMemory() - runtime.freeMemory();
        long memoryIncrease = finalMemory - initialMemory;

        // Assert
        System.out.printf("Memory increase after %d iterations: %d bytes%n",
                iterations, memoryIncrease);

        assertThat(memoryIncrease)
                .as("Memory increase should be reasonable")
                .isLessThan(10 * 1024 * 1024); // 10MB
    }

    @Test
    @DisplayName("Should handle database availability flapping")
    void shouldHandleDatabaseAvailabilityFlapping() {
        // Arrange - simulate database going up and down
        when(databaseHealthcheck.isDatabaseAvailable())
                .thenReturn(true)
                .thenReturn(false)
                .thenReturn(true)
                .thenReturn(false)
                .thenReturn(true);

        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger failureCount = new AtomicInteger();

        // Act
        for (int i = 0; i < 5; i++) {
            try {
                recordService.getTimePoints();
                successCount.incrementAndGet();
            } catch (DataAccessResourceFailureException e) {
                failureCount.incrementAndGet();
            }
        }

        // Assert
        assertThat(successCount.get()).isEqualTo(3); // 3 successful calls
        assertThat(failureCount.get()).isEqualTo(2); // 2 failed calls
    }

    @Test
    @DisplayName("Should scale with increasing dataset size")
    void shouldScaleWithIncreasingDatasetSize() {
        // Test different dataset sizes
        int[] datasetSizes = {100, 1000, 5000, 10000};
        double[] expectedMaxTimes = {10, 20, 40, 80}; // ms

        for (int i = 0; i < datasetSizes.length; i++) {
            int size = datasetSizes[i];
            List<TimePointEntity> dataset = new ArrayList<>();
            for (int j = 0; j < size; j++) {
                dataset.add(new TimePointEntity(Instant.now()));
            }

            when(timestampRepository.findAll()).thenReturn(dataset);

            long startTime = System.nanoTime();
            List<TimePointDto> result = recordService.getTimePoints();
            long duration = System.nanoTime() - startTime;

            assertThat(result).hasSize(size);

            double durationMs = duration / 1_000_000.0;
            System.out.printf("Dataset size %d: %.2f ms%n", size, durationMs);

            assertThat(durationMs)
                    .as("Processing %d records should take less than %.0f ms",
                            size, expectedMaxTimes[i])
                    .isLessThan(expectedMaxTimes[i]);
        }
    }
}