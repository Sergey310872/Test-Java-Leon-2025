package ru.sergey310872.webjavaapp.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class RecordServiceTest {
    @Mock
    private TimestampRepository timestampRepository;

    private RecordService recordService;

    @BeforeEach
    void setUp() {
        recordService = new RecordService(timestampRepository);
    }

    @Test
    @DisplayName("Должен быть возвращен пустой список, когда из репозитория приходит Null")
    void testGetTimePoints_ShouldReturnEmptyListWhenRepositoryReturnsNull() {
        when(timestampRepository.findAll()).thenReturn(null);

        List<TimePointDto> result = recordService.getTimePoints();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(timestampRepository).findAll();
    }

    @Test
    @DisplayName("Должен быть возвращен список TimePointDto с сохранением порядка.")
    void testGetTimePoints_ShouldReturnListOfTimePointDtoWithMaintainOrder() {
        Instant baseTime = Instant.parse("2025-01-01T10:00:00Z");
        TimePointEntity entity1 = new TimePointEntity(baseTime);
        TimePointEntity entity2 = new TimePointEntity(baseTime.plusSeconds(1));
        TimePointEntity entity3 = new TimePointEntity(baseTime.plusSeconds(2));

        List<TimePointEntity> entities = Arrays.asList(entity1, entity2, entity3);

        when(timestampRepository.findAll()).thenReturn(entities);

        List<TimePointDto> result = recordService.getTimePoints();

        assertNotNull(result);
        assertEquals(3, result.size());

        // Проверяем порядок полученных из репозитория данных
        assertEquals(3, result.size());
        assertEquals(baseTime, result.get(0).getTimestamp());
        assertEquals(baseTime.plusSeconds(1), result.get(1).getTimestamp());
        assertEquals(baseTime.plusSeconds(2), result.get(2).getTimestamp());

        verify(timestampRepository).findAll();
    }
}
