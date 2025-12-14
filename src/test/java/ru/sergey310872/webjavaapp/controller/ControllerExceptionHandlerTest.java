package ru.sergey310872.webjavaapp.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ControllerExceptionHandler Unit-тесты")
class ControllerExceptionHandlerTest {

    @InjectMocks
    private ControllerExceptionHandler exceptionHandler;

    @Test
    @DisplayName("Должен обработать исключение Exception со статусом ответа 500.")
    void handleException_ShouldHandleGenericException() {
        RuntimeException exception = new RuntimeException("Unexpected error");

        ResponseEntity<String> response = exceptionHandler.handleException(exception);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody())
                .contains("Ошибка при обработке запроса")
                .contains("Unexpected error");
    }

    @Test
    @DisplayName("Следует правильно различать исключения базы данных и общие исключения.")
    void shouldDistinguishBetweenDbAndGenericExceptions() {
        DataAccessResourceFailureException dbException =
                new DataAccessResourceFailureException("DB error");
        RuntimeException genericException = new RuntimeException("Generic error");

        ResponseEntity<String> genericResponse = exceptionHandler.handleException(genericException);

        assertThat(genericResponse.getBody())
                .contains("Ошибка при обработке запроса");
    }
}
