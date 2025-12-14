package ru.sergey310872.webjavaapp.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("RecordService Integration Tests with H2")
class RecordServiceIT {

    @Autowired
    private RecordService recordService;

    @Autowired
    private TimestampRepository timestampRepository;

    @BeforeEach
    void setUp() {
        timestampRepository.deleteAll();
    }

    @Test
    @DisplayName("Получаем TimePoint из базы данных H2.")
    void shouldRetrieveTimePointsFromRealDatabase() {
        timestampRepository.saveAll(List.of(
                new TimePointEntity(Instant.parse("2025-01-01T10:00:00Z")),
                new TimePointEntity(Instant.parse("2025-01-01T10:00:01Z")),
                new TimePointEntity(Instant.parse("2025-01-01T10:00:02Z"))
        ));

        List<TimePointDto> result = recordService.getTimePoints();

        assertThat(result)
                .hasSize(3)
                .extracting(TimePointDto::getTimestamp)
                .containsExactly(
                        Instant.parse("2025-01-01T10:00:00Z"),
                        Instant.parse("2025-01-01T10:00:01Z"),
                        Instant.parse("2025-01-01T10:00:02Z")
                );
    }

    @Test
    @DisplayName("Должен возвращаться пустой список, когда база данных пуста")
    void shouldReturnEmptyListWhenDatabaseIsEmpty() {
        List<TimePointDto> result = recordService.getTimePoints();

        assertThat(result).isEmpty();
    }
}