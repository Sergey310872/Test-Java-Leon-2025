package ru.sergey310872.webjavaapp.controller;

import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@Log4j2
@ControllerAdvice
public class ControllerExceptionHandler {

    @ExceptionHandler(DataAccessResourceFailureException.class)
    public ResponseEntity<String> handleExceptionDB(Exception ex) {
        log.error("Ошибка при обращении к БД: {}", ex.getMessage());
        return new ResponseEntity<>("Ошибка при обращении к БД: " + ex.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleException(Exception ex) {
        log.error("ИСКЛЮЧЕНИЕ в HANDLER: {}", ex.getMessage());
        return new ResponseEntity<>("Ошибка при обработке запроса:" + ex.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
