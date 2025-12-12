package ru.sergey310872.webjavaapp.integration_tests.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;
import ru.sergey310872.webjavaapp.service.DatabaseHealthcheck;
import ru.sergey310872.webjavaapp.service.RecordService;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("RecordService Integration Tests with H2")
class RecordServiceIntegrationTestIT {

    @Autowired
    private RecordService recordService;

    @Autowired
    private TimestampRepository timestampRepository;

    @MockBean
    private DatabaseHealthcheck databaseHealthcheck;

    @BeforeEach
    void setUp() {
        timestampRepository.deleteAll();
        when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(true);
    }

    @Test
    @DisplayName("Получаем TimePoint из базы данных H2.")
    void shouldRetrieveTimePointsFromRealDatabase() {
        timestampRepository.saveAll(List.of(
                new TimePointEntity(Instant.parse("2024-01-01T10:00:00Z")),
                new TimePointEntity(Instant.parse("2024-01-01T10:00:01Z")),
                new TimePointEntity(Instant.parse("2024-01-01T10:00:02Z"))
        ));

        List<TimePointDto> result = recordService.getTimePoints();

        assertThat(result)
                .hasSize(3)
                .extracting(TimePointDto::getTimestamp)
                .containsExactly(
                        Instant.parse("2024-01-01T10:00:00Z"),
                        Instant.parse("2024-01-01T10:00:01Z"),
                        Instant.parse("2024-01-01T10:00:02Z")
                );
    }

    @Test
    @DisplayName("Должен возвращаться пустой список, когда база данных пуста")
    void shouldReturnEmptyListWhenDatabaseIsEmpty() {
        List<TimePointDto> result = recordService.getTimePoints();

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Должен генерировать исключение, когда база данных недоступна.")
    void shouldThrowExceptionWhenDatabaseIsUnavailable() {
        when(databaseHealthcheck.isDatabaseAvailable()).thenReturn(false);

        assertThatThrownBy(() -> recordService.getTimePoints())
                .isInstanceOf(DataAccessResourceFailureException.class)
                .hasMessageContaining("База данных временно недоступна");
    }
}