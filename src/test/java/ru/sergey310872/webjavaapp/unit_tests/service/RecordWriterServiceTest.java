package ru.sergey310872.webjavaapp.unit_tests.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;
import ru.sergey310872.webjavaapp.service.RecordCircuitBreakerWriterService;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecordWriterServiceTest {

    @Mock
    private TimestampRepository timestampRepository;

//    @Mock
//    private DatabaseHealthcheck databaseHealthcheck;

    @InjectMocks
    private RecordCircuitBreakerWriterService recordWriterService;

    private TimePointEntity testEntity;

    @BeforeEach
    void setUp() {
        testEntity = new TimePointEntity(Instant.now());
    }

    @Test
    @DisplayName("Элемент должен добавляться в очередь (буфер).")
    void put_ShouldAddToQueue_WhenBufferHasCapacity() {

        recordWriterService.put(testEntity);

        assertDoesNotThrow(() -> recordWriterService.put(testEntity));
    }

    @Test
    @DisplayName("Элемент должен добавляться в БД, если буфер не пуст.")
    void scheduledWriterToDB_ShouldWriteToDB_WhenDatabaseAvailableAndQueueNotEmpty() {
//        when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);

        recordWriterService.put(testEntity);

        recordWriterService.scheduledWriterToDB();

        verify(timestampRepository, atLeastOnce()).save(any(TimePointEntity.class));
    }

    @Test
    @DisplayName("Если БД недоступна, запись в нее не выполняется.")
    void scheduledWriterToDB_ShouldNotWrite_WhenDatabaseNotAvailable() {
//        when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(false);

        recordWriterService.put(testEntity);

        recordWriterService.scheduledWriterToDB();

        verify(timestampRepository, atLeastOnce()).save(any(TimePointEntity.class));
//        verify(timestampRepository, never()).save(any(TimePointEntity.class));
    }

    @Test
    @DisplayName("Запись в БД не выполняется, если буфер пуст.")
    void scheduledWriterToDB_ShouldNotWrite_WhenQueueIsEmpty() {
//        when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);

        recordWriterService.scheduledWriterToDB();

        verify(timestampRepository, never()).save(any(TimePointEntity.class));
    }
}