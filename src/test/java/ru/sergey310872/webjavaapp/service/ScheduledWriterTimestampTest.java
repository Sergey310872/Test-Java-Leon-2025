package ru.sergey310872.webjavaapp.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.concurrent.ScheduledThreadPoolExecutor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScheduledWriterTimestampTest {
    @Mock
    private RecordCircuitBreakerWriterService recordWriterService;

    private ScheduledWriterTimestamp scheduledWriterTimestamp;

    // Для захвата конструктора ScheduledThreadPoolExecutor
    private MockedConstruction<ScheduledThreadPoolExecutor> mockedThreadPoolConstruction;

    @BeforeEach
    void setUp() {
        // Мокаем конструктор ScheduledThreadPoolExecutor
        mockedThreadPoolConstruction = Mockito.mockConstruction(
                ScheduledThreadPoolExecutor.class,
                (mock, context) -> {
                    when(mock.scheduleAtFixedRate(any(Runnable.class), anyLong(), anyLong(), any()))
                            .thenReturn(null);
                }
        );

        // Создаем экземпляр тестируемого класса
        scheduledWriterTimestamp = new ScheduledWriterTimestamp(recordWriterService);
    }

    @AfterEach
    void tearDown() {
        if (mockedThreadPoolConstruction != null) {
            mockedThreadPoolConstruction.close();
        }
    }

    @Test
    @DisplayName("Должен быть создан ExecutorService")
    void testConstructor_ShouldCreateExecutorService() {
        // Проверяем, что конструктор был вызван
        assertEquals(1, mockedThreadPoolConstruction.constructed().size());

        ScheduledThreadPoolExecutor executor = mockedThreadPoolConstruction.constructed().get(0);
        assertNotNull(executor);
    }

    @Test
    @DisplayName("Должен быть создан и сохранен TimePointEntity")
    void testTimestampGeneration_ShouldCreateTimePointEntity() throws Exception {
        Instant fixedInstant = Instant.parse("2025-01-01T10:00:00Z");
        // Используем MockedStatic для мока статических методов Instant
        try (MockedStatic<Instant> mockedInstant = mockStatic(Instant.class)) {
            mockedInstant.when(Instant::now).thenReturn(fixedInstant);

            // Создаем новый экземпляр для проверки логики внутри Runnable
            mockedThreadPoolConstruction.close(); // закрываем предыдущий мок

            mockedThreadPoolConstruction = Mockito.mockConstruction(
                    ScheduledThreadPoolExecutor.class,
                    (mock, context) -> {
                        // Захватываем Runnable для проверки его логики
                        doAnswer(invocation -> {
                            Runnable runnable = invocation.getArgument(0);
                            runnable.run(); // Запускаем задачу для проверки
                            return null;
                        }).when(mock).scheduleAtFixedRate(any(Runnable.class), anyLong(), anyLong(), any());
                    }
            );

            // Создаем экземпляр, который запустит наш runnable
            scheduledWriterTimestamp = new ScheduledWriterTimestamp(recordWriterService);

            // Проверяем, что TimePointEntity был создан с правильным Instant
            verify(recordWriterService).put(argThat(timePoint ->
                    timePoint != null && timePoint.getTimestamp() != null
                            && timePoint.getTimestamp().equals(fixedInstant)
            ));
        }
    }
}
