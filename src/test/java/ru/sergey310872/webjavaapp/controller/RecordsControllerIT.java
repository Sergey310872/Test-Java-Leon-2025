package ru.sergey310872.webjavaapp.controller;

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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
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
@Import(ControllerExceptionHandler.class)
@ActiveProfiles("test")
@DisplayName("RecordsController Integration Tests")
class RecordsControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockBean
    private RecordService recordService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(webApplicationContext)
                .build();
    }

    @Test
    @DisplayName("GET / должен возвращаться статус 200 с данными.")
    void getRecords_ShouldReturn200WithData() throws Exception {
        List<TimePointDto> listTimePointDto = Arrays.asList(
                new TimePointDto(Instant.parse("2025-01-01T10:00:00Z")),
                new TimePointDto(Instant.parse("2025-01-01T10:00:01Z"))
        );

        when(recordService.getTimePoints()).thenReturn(listTimePointDto);

        mockMvc.perform(get("/records")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].timestamp").value("2025-01-01T10:00:00Z"))
                .andExpect(jsonPath("$[1].timestamp").value("2025-01-01T10:00:01Z"));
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
    @DisplayName("GET / обрабатывается общее исключение и возвращается статус ответа 500.")
    void getRecords_ShouldHandleGenericExceptions() throws Exception {
        when(recordService.getTimePoints()).thenThrow(new RuntimeException("Unexpected error"));

        mockMvc.perform(get("/records")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("Ошибка при обработке запроса")
                ));
    }
}
