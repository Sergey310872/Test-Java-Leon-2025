package ru.sergey310872.webjavaapp.integration_tests.controller;

import com.jayway.jsonpath.internal.function.text.Concatenate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import ru.sergey310872.webjavaapp.controller.ControllerExceptionHandler;
import ru.sergey310872.webjavaapp.controller.RecordsController;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.service.RecordService;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RecordsController.class)
@Import(ControllerExceptionHandler.class) // Важно: импортируем обработчик исключений
@ActiveProfiles("test")
@DisplayName("RecordsController Integration Tests")
class RecordsControllerIntegrationTestIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockBean
    private RecordService recordService;

    @BeforeEach
    void setUp() {
        // Перестраиваем MockMvc с правильным контекстом
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .build();
    }

    @Test
    @DisplayName("GET / должен возвращаться статус 200 с данными.")
    void getRecords_ShouldReturn200WithData() throws Exception {
        // Arrange
        List<TimePointDto> listTimePointDto = Arrays.asList(
                new TimePointDto(Instant.parse("2024-01-01T10:00:00Z")),
                new TimePointDto(Instant.parse("2024-01-01T10:00:01Z"))
        );
        when(recordService.getTimePoints()).thenReturn(listTimePointDto);

        ResultActions resultActions = mockMvc.perform(get("/records").contentType(MediaType.APPLICATION_JSON));
        int status = resultActions.andReturn().getResponse().getStatus();
        mockMvc.perform(get("/records")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].timestamp").value("2024-01-01T10:00:00Z"))
                .andExpect(jsonPath("$[1].timestamp").value("2024-01-01T10:00:01Z"));
    }

    @Test
    @DisplayName("GET / должен возвращаться статус 200 с пустым списком.")
    void getRecords_ShouldReturn200WithEmptyArray() throws Exception {
        when(recordService.getTimePoints()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/records")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("GET / должен возвращаться статус 500, когда база данных недоступна.")
    void getRecords_ShouldReturn500WhenDatabaseUnavailable() throws Exception {
        when(recordService.getTimePoints()).thenThrow(
                new org.springframework.dao.DataAccessResourceFailureException("База данных временно недоступна")
        );

        mockMvc.perform(get("/records")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("Ошибка при обращении к БД")
                ));
    }

    @Test
    @DisplayName("GET / обрабатывается общее исключение и возвращается статус ответа 500.")
    void getRecords_ShouldHandleGenericExceptions() throws Exception {
        when(recordService.getTimePoints()).thenThrow(
                new RuntimeException("Unexpected error")
        );

        mockMvc.perform(get("/records")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("Ошибка при обработке запроса")
                ));
    }
}