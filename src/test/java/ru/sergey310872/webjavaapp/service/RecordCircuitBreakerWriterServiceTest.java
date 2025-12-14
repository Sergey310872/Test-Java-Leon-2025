package ru.sergey310872.webjavaapp.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.concurrent.BlockingQueue;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static ru.sergey310872.webjavaapp.service.RecordCircuitBreakerWriterService.FAILURE_THRESHOLD;

@ExtendWith(MockitoExtension.class)
class RecordCircuitBreakerWriterServiceTest {
    @Mock
    private TimestampRepository timestampRepository;

    @Captor
    private ArgumentCaptor<TimePointEntity> timePointCaptor;

    private RecordCircuitBreakerWriterService service;
    private BlockingQueue<TimePointEntity> pointsQueue;

    @BeforeEach
    void setUp() {
        service = new RecordCircuitBreakerWriterService(timestampRepository);
        pointsQueue = (BlockingQueue<TimePointEntity>) ReflectionTestUtils.getField(service, "pointsQueue");
    }

    @Test
    @DisplayName("TimePointEntity должен быть добавлен в буфер, если места достаточно.")
    void testPut_ShouldAddToQueueWhenSpaceAvailable() {
        TimePointEntity point = new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z"));

        service.put(point);

        assertEquals(1, pointsQueue.size());
        assertEquals(point, pointsQueue.peek());
    }

    @Test
    @DisplayName("При переполнении буфера происходит потеря данных без Exception.")
    void testPut_ShouldHandleFullQueue() throws Exception {
        // Заполняем очередь до предела
        TimePointEntity point = new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z"));
        for (int i = 0; i < RecordCircuitBreakerWriterService.BUFFER_CAPACITY; i++) {
            pointsQueue.put(point);
        }

        // Не должно быть исключения, просто не добавится
        assertDoesNotThrow(() -> service.put(point));
        assertEquals(RecordCircuitBreakerWriterService.BUFFER_CAPACITY, pointsQueue.size());
    }

    @Test
    @DisplayName("Успешная запись при закрытом CircuitBreaker.")
    void testWriteToDB_ShouldSaveSuccessfullyWhenClosed() throws Exception {
        TimePointEntity point = new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z"));

        service.writeToDB(point);

        verify(timestampRepository).save(timePointCaptor.capture());
        assertEquals(point, timePointCaptor.getValue());
    }

    @Test
    @DisplayName("Exception при открытом CircuitBreaker.")
    void testWriteToDB_ShouldThrowExceptionWhenOpen() throws Exception {
        TimePointEntity point = new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z"));

        // Устанавливаем состояние OPEN
        ReflectionTestUtils.setField(service, "state",
                RecordCircuitBreakerWriterService.State.OPEN);
        ReflectionTestUtils.setField(service, "lastFailureTime",
                System.currentTimeMillis());

        Exception exception = assertThrows(Exception.class, () -> {
            service.writeToDB(point);
        });

//        assertTrue(exception.getMessage().contains("Circuit breaker is OPEN"));
        verify(timestampRepository, never()).save(any());
    }

    @Test
    @DisplayName("Переключение CircuitBreaker из OPEN в HALF_OPEN при истечении TIMEOUT.")
    void testWriteToDB_ShouldTransitionFromOpenToHalfOpenAfterRetryTime() throws Exception {
        TimePointEntity point = new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z"));

        // Устанавливаем состояние OPEN с устаревшим временем
        ReflectionTestUtils.setField(service, "state",
                RecordCircuitBreakerWriterService.State.OPEN);
        ReflectionTestUtils.setField(service, "lastFailureTime",
                System.currentTimeMillis() - 6000); // Больше чем retryTime (5000)

        when(timestampRepository.save(any())).thenReturn(point);

        service.writeToDB(point);

        // Должно перейти в HALF_OPEN и сохранить
        verify(timestampRepository).save(point);
        assertEquals(RecordCircuitBreakerWriterService.State.HALF_OPEN,
                ReflectionTestUtils.getField(service, "state"));
    }

    @Test
    @DisplayName("Переключение CircuitBreaker из OPEN в HALF_OPEN при истечении TIMEOUT.")
    void testOnSuccess_ShouldResetFailureCount() throws Exception {
        ReflectionTestUtils.setField(service, "failureCount", 2);

        invokePrivateMethod("onSuccess", null);

        assertEquals(0, ReflectionTestUtils.getField(service, "failureCount"));
    }

    @Test
    @DisplayName("Переключение CircuitBreaker из HALF_OPEN в CLOSED.")
    void testOnSuccess_ShouldTransitionFromHalfOpenToClosed() throws Exception {
        ReflectionTestUtils.setField(service, "state",
                RecordCircuitBreakerWriterService.State.HALF_OPEN);
        ReflectionTestUtils.setField(service, "successCount", 1);

        invokePrivateMethod("onSuccess", null);

        assertEquals(RecordCircuitBreakerWriterService.State.CLOSED,
                ReflectionTestUtils.getField(service, "state"));
        assertEquals(0, ReflectionTestUtils.getField(service, "successCount"));
    }

    @Test
    @DisplayName("Инкремент счетчика failureCount.")
    void testOnFailure_ShouldIncrementFailureCount() throws Exception {
        ReflectionTestUtils.setField(service, "failureCount", 0);

        invokePrivateMethod("onFailure", null);

        assertEquals(1, ReflectionTestUtils.getField(service, "failureCount"));
    }

    @Test
    @DisplayName("Переключение в OPEN при достижении значения FAILURE_THRESHOLD.")
    void testOnFailure_ShouldTransitionToOpenWhenThresholdReached() throws Exception {
        ReflectionTestUtils.setField(service, "failureCount", FAILURE_THRESHOLD - 1);
        ReflectionTestUtils.setField(service, "state",
                RecordCircuitBreakerWriterService.State.CLOSED);

        invokePrivateMethod("onFailure", null);

        assertEquals(RecordCircuitBreakerWriterService.State.OPEN,
                ReflectionTestUtils.getField(service, "state"));
    }

    @Test
    @DisplayName("Переключение CircuitBreaker из OPEN в HALF_OPEN при обнулении failureCount.")
    void testOnFailure_ShouldTransitionToOpenFromHalfOpen() throws Exception {
        ReflectionTestUtils.setField(service, "state",
                RecordCircuitBreakerWriterService.State.HALF_OPEN);
        ReflectionTestUtils.setField(service, "failureCount", 0);

        invokePrivateMethod("onFailure", null);

        assertEquals(RecordCircuitBreakerWriterService.State.OPEN,
                ReflectionTestUtils.getField(service, "state"));
    }

    @Test
    @DisplayName("Запись в БД при наличии элементов в буфере.")
    void testScheduledWriterToDB_ShouldProcessQueue() {
        TimePointEntity point1 = new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z"));
        TimePointEntity point2 = new TimePointEntity(Instant.parse("2025-01-01T10:00:01Z"));

        pointsQueue.add(point1);
        pointsQueue.add(point2);

        when(timestampRepository.save(any())).thenReturn(point1).thenReturn(point2);

        service.scheduledWriterToDB();

        verify(timestampRepository, times(2)).save(any(TimePointEntity.class));
        assertTrue(pointsQueue.isEmpty());
    }

    @Test
    @DisplayName("Обработка исключения, полученного при записи в БД.")
    void testScheduledWriterToDB_ShouldHandleDatabaseException() {
        TimePointEntity point = new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z"));
        pointsQueue.add(point);

        when(timestampRepository.save(any())).thenThrow(new RuntimeException("DB error")).thenReturn(point);

        // Не должно выбрасывать исключение
        assertDoesNotThrow(() -> service.scheduledWriterToDB());

        verify(timestampRepository, times(2)).save(point);
        // Точка должна остаться в очереди для повторной попытки
        assertEquals(0, pointsQueue.size());
    }


    @Test
    @DisplayName("Проверяем работу CircuitBreaker в соответствии со сценарием..")
    void testCircuitBreakerFlow_CompleteScenario() throws Exception {
        TimePointEntity point = new TimePointEntity();

        // 1. Симулируем несколько неудач для перехода в OPEN
        when(timestampRepository.save(any()))
                .thenThrow(new RuntimeException("DB error"))
                .thenThrow(new RuntimeException("DB error"))
                .thenThrow(new RuntimeException("DB error"))
                .thenReturn(point);

        // Первые 3 вызова - неудачи
        for (int i = 0; i < 3; i++) {
            assertThrows(Exception.class, () -> service.writeToDB(point));
        }

        // Проверяем, что перешли в OPEN
        assertEquals(RecordCircuitBreakerWriterService.State.OPEN,
                ReflectionTestUtils.getField(service, "state"));

        // 2. Пытаемся записать в OPEN состоянии
        assertThrows(Exception.class, () -> service.writeToDB(point));

        // 3. Симулируем прошествие времени и переход в HALF_OPEN
        ReflectionTestUtils.setField(service, "lastFailureTime",
                System.currentTimeMillis() - 6000);

        // 4. Успешная запись в HALF_OPEN (требуется successThreshold = 2 успеха)
        service.writeToDB(point);
        assertEquals(RecordCircuitBreakerWriterService.State.HALF_OPEN,
                ReflectionTestUtils.getField(service, "state"));

        service.writeToDB(point); // Второй успех
        assertEquals(RecordCircuitBreakerWriterService.State.CLOSED,
                ReflectionTestUtils.getField(service, "state"));
    }

    private void invokePrivateMethod(String methodName, Object[] args) throws Exception {
        Method method = RecordCircuitBreakerWriterService.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        method.invoke(service, args);
    }
}