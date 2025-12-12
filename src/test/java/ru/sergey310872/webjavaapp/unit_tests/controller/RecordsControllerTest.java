package ru.sergey310872.webjavaapp.unit_tests.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ru.sergey310872.webjavaapp.controller.RecordsController;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.service.RecordService;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("RecordsController Unit Tests")
class RecordsControllerTest {

    @Mock
    private RecordService recordService;

    @InjectMocks
    private RecordsController recordsController;

    private List<TimePointDto> testTimePoints;

    @BeforeEach
    void setUp() {
        testTimePoints = Arrays.asList(
                new TimePointDto(Instant.parse("2024-01-01T10:00:00Z")),
                new TimePointDto(Instant.parse("2024-01-01T10:00:01Z")),
                new TimePointDto(Instant.parse("2024-01-01T10:00:02Z"))
        );
    }

    @Test
    @DisplayName("Должен вернуться статус ответа 200 OK со списком TimePoints")
    void getRecords_ShouldReturnOkWithTimePoints_WhenServiceReturnsData() {
        // Given
        when(recordService.getTimePoints()).thenReturn(testTimePoints);

        // When
        ResponseEntity<List<TimePointDto>> response = recordsController.getRecords();

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .isNotNull()
                .hasSize(3)
                .containsExactlyElementsOf(testTimePoints);

        verify(recordService, times(1)).getTimePoints();
    }

    @Test
    @DisplayName("Должен вернуться статус ответа  200 OK с пустым списком, когда записей ещё нет.")
    void getRecords_ShouldReturnOkWithEmptyList_WhenServiceReturnsEmptyList() {
        // Given
        when(recordService.getTimePoints()).thenReturn(Collections.emptyList());

        // When
        ResponseEntity<List<TimePointDto>> response = recordsController.getRecords();

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody())
                .isNotNull()
                .isEmpty();

        verify(recordService, times(1)).getTimePoints();
    }

    @Test
    @DisplayName("Проверяем на исключение DataAccessResourceFailureException")
    void getRecords_ShouldPropagateException_WhenServiceThrowsDataAccessException() {
        // Given
        DataAccessResourceFailureException expectedException =
                new DataAccessResourceFailureException("База данных временно недоступна.");
        when(recordService.getTimePoints()).thenThrow(expectedException);

        // When & Then
        DataAccessResourceFailureException thrown = assertThrows(
                DataAccessResourceFailureException.class,
                () -> recordsController.getRecords()
        );

        assertThat(thrown).isSameAs(expectedException);
        assertThat(thrown.getMessage()).contains("База данных временно недоступна.");
    }
}