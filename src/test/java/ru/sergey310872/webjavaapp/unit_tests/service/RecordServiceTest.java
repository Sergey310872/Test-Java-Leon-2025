package ru.sergey310872.webjavaapp.unit_tests.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.QueryTimeoutException;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;
import ru.sergey310872.webjavaapp.service.RecordService;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RecordService Unit Tests")
class RecordServiceTest {

    @Mock
    private TimestampRepository timestampRepository;

    @InjectMocks
    private RecordService recordService;

    private List<TimePointEntity> testEntities;

    @BeforeEach
    void setUp() {
        testEntities = Arrays.asList(
                new TimePointEntity(Instant.parse("2024-01-01T10:00:00Z")),
                new TimePointEntity(Instant.parse("2024-01-01T10:00:01Z")),
                new TimePointEntity(Instant.parse("2024-01-01T10:00:02Z"))
        );
    }

    @Nested
    @DisplayName("getTimePoints() method")
    class GetTimePointsTests {

        @Test
        @DisplayName("Должен возвращать список TimePointDto, когда база данных доступна.")
        void getTimePoints_ShouldReturnDtos_WhenDatabaseAvailable() {

//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(testEntities);

            List<TimePointDto> result = recordService.getTimePoints();

            assertThat(result)
                    .isNotNull()
                    .hasSize(3)
                    .extracting(TimePointDto::getTimestamp)
                    .containsExactly(
                            Instant.parse("2024-01-01T10:00:00Z"),
                            Instant.parse("2024-01-01T10:00:01Z"),
                            Instant.parse("2024-01-01T10:00:02Z")
                    );

//            verify(databaseHealthcheck, times(1)).isDatabaseAvailable();
            verify(timestampRepository, times(1)).findAll();
//            verifyNoMoreInteractions(databaseHealthcheck, timestampRepository);
            verifyNoMoreInteractions(timestampRepository);
        }

//        @Test
//        @DisplayName("Должен вызывать исключение DataAccessResourceFailureException, когда база данных недоступна.")
//        void getTimePoints_ShouldThrowException_WhenDatabaseUnavailable() {
////            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(false);
//
//            DataAccessResourceFailureException exception = assertThrows(
//                    DataAccessResourceFailureException.class,
//                    () -> recordService.getTimePoints()
//            );
//
//            assertThat(exception)
//                    .hasMessageContaining("База данных временно недоступна");
//
////            verify(databaseHealthcheck, times(1)).isDatabaseAvailable();
//            verify(timestampRepository, never()).findAll();
//        }

        @Test
        @DisplayName("Следует корректно обрабатывать пустую базу данных.")
        void getTimePoints_ShouldReturnEmptyList_WhenNoRecords() {
//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(Collections.emptyList());

            List<TimePointDto> result = recordService.getTimePoints();

            assertThat(result).isNotNull().isEmpty();
        }

        @Test
        @DisplayName("Следует корректно обрабатывать null из репозитория")
        void getTimePoints_ShouldHandleNullFromRepository() {
//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(null);

            List<TimePointDto> result = recordService.getTimePoints();

            assertThat(result).isNotNull().isEmpty();
        }

        @Test
        @DisplayName("Должен эффективно обрабатывать большой набор данных.")
        void getTimePoints_ShouldHandleLargeDataset() {
            List<TimePointEntity> largeList = IntStream.range(0, 5000)
                    .mapToObj(i -> new TimePointEntity(Instant.now().plusSeconds(i)))
                    .collect(Collectors.toList());

//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(largeList);

            long startTime = System.currentTimeMillis();
            List<TimePointDto> result = assertDoesNotThrow(() -> recordService.getTimePoints());
            long duration = System.currentTimeMillis() - startTime;

            assertThat(result).hasSize(5000);
            assertThat(duration)
                    .as("Processing 5000 records should take less than 100ms")
                    .isLessThan(100);
        }

        @Test
        @DisplayName("Следует соблюдать хронологический порядок")
        void getTimePoints_ShouldMaintainOrder() {
            List<TimePointEntity> shuffled = new ArrayList<>(testEntities);
            Collections.shuffle(shuffled);

//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(shuffled);

            List<TimePointDto> result = recordService.getTimePoints();

            assertThat(result)
                    .extracting(TimePointDto::getTimestamp)
                    .containsExactly(
                            shuffled.get(0).getTimestamp(),
                            shuffled.get(1).getTimestamp(),
                            shuffled.get(2).getTimestamp()
                    );
        }

        @Test
        @DisplayName("Должен безопасно обрабатывать параллельный доступ.")
        void getTimePoints_ShouldBeThreadSafe() throws InterruptedException {
//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(testEntities);

            int threadCount = 50;
            Set<Thread> threads = new HashSet<>();
            ConcurrentHashMap<Integer, List<TimePointDto>> results = new ConcurrentHashMap<>();

            for (int i = 0; i < threadCount; i++) {
                final int threadId = i;
                Thread thread = new Thread(() -> {
                    List<TimePointDto> result = recordService.getTimePoints();
                    results.put(threadId, result);
                });
                threads.add(thread);
                thread.start();
            }

            for (Thread thread : threads) {
                thread.join(1000);
            }

            assertThat(results).hasSize(threadCount);
            results.values().forEach(result -> {
                assertThat(result).hasSize(3);
            });

//            verify(databaseHealthcheck, atLeast(threadCount)).isDatabaseAvailable();
            verify(timestampRepository, atLeast(threadCount)).findAll();
        }
    }

//    @Nested
//    @DisplayName("Сценарии доступности баз данных")
//    class DatabaseAvailabilityTests {
//
//        @Test
//        @DisplayName("Следует проверять доступность базы данных перед каждым вызовом.")
//        void shouldCheckDatabaseAvailabilityBeforeEachCall() {
////            when(databaseHealthcheck.isDatabaseAvailable())
////                    .thenReturn(true)
////                    .thenReturn(false)
////                    .thenReturn(true);
//            when(timestampRepository.findAll()).thenReturn(testEntities);
//
//            assertDoesNotThrow(() -> recordService.getTimePoints());
//
//            assertThrows(DataAccessResourceFailureException.class,
//                    () -> recordService.getTimePoints());
//
//            assertDoesNotThrow(() -> recordService.getTimePoints());
//
////            verify(databaseHealthcheck, times(3)).isDatabaseAvailable();
//        }
//    }

    @Nested
    @DisplayName("Сценарии обработки ошибок.")
    class ErrorHandlingTests {

        static Stream<Arguments> databaseExceptions() {
            return Stream.of(
                    Arguments.of(new QueryTimeoutException("Query timeout")),
                    Arguments.of(new DataAccessResourceFailureException("Connection lost"))
            );
        }

        @ParameterizedTest
        @MethodSource("databaseExceptions")
        @DisplayName("Следует выбрасывать исключения из репозитория")
        void shouldPropagateRepositoryExceptions(DataAccessException exception) {
//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenThrow(exception);

            assertThatThrownBy(() -> recordService.getTimePoints())
                    .isInstanceOf(exception.getClass())
                    .hasMessage(exception.getMessage());
        }

        @Test
        @DisplayName("Следует корректно обрабатывать значение null в TimePointEntity")
        void shouldHandleNullTimestampInEntity() {
            TimePointEntity entityWithNull = new TimePointEntity(null);
//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(List.of(entityWithNull));

            List<TimePointDto> result = recordService.getTimePoints();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getTimestamp()).isNull();
        }
    }

    @Nested
    @DisplayName("Тесты на производительность и память")
    class PerformanceTests {

        @Test
        @DisplayName("При больших наборах данных не должно быть утечки памяти.")
        void shouldNotHaveMemoryLeak() {
            List<TimePointEntity> entities = IntStream.range(0, 100000)
                    .mapToObj(i -> new TimePointEntity(Instant.now()))
                    .collect(Collectors.toList());

//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenReturn(entities);

            recordService.getTimePoints();

            Runtime runtime = Runtime.getRuntime();
            runtime.gc();
            long initialMemory = runtime.totalMemory() - runtime.freeMemory();

            for (int i = 0; i < 100; i++) {
                recordService.getTimePoints();
            }

            runtime.gc();
            long finalMemory = runtime.totalMemory() - runtime.freeMemory();
            long memoryIncrease = finalMemory - initialMemory;

            assertThat(memoryIncrease)
                    .as("Memory increase should be reasonable after 100 iterations")
                    .isLessThan(50 * 1024 * 1024); // 50MB
        }

        @Test
        @DisplayName("Обработка backpressure из медленной базы данных.")
        void shouldHandleSlowDatabaseResponse() {
//            when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
            when(timestampRepository.findAll()).thenAnswer(invocation -> {
                Thread.sleep(100); // Simulate slow database
                return testEntities;
            });

            long startTime = System.currentTimeMillis();
            List<TimePointDto> result = recordService.getTimePoints();
            long duration = System.currentTimeMillis() - startTime;

            assertThat(result).isNotEmpty();
            assertThat(duration).isGreaterThanOrEqualTo(100);
        }
    }
}
