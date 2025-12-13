package ru.sergey310872.webjavaapp.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeoutException;

@Slf4j
@Service
@EnableScheduling
public class RecordCircuitBreakerWriterService {
    enum State {
        CLOSED, OPEN, HALF_OPEN
    }

    private State state = State.CLOSED;
    private int failureCount = 0;
    private int successCount = 0;
    private final int failureThreshold = 3;
    private final int successThreshold = 2;
//    private final long timeout = 5000;
    private final long retryTime = 5000;
    private long lastFailureTime;

    public static final Integer BUFFER_CAPACITY = 10000;
    public static final Integer WARNING_DIFFERENCE_BUFFER_SIZE = 10;

    private final TimestampRepository timestampRepository;
    private final BlockingQueue<TimePointEntity> pointsQueue;
    private final DatabaseHealthcheck databaseHealthcheck;
    private Integer currentBufferSize;

    @Autowired
    public RecordCircuitBreakerWriterService(TimestampRepository timestampRepository, DatabaseHealthcheck databaseHealthcheck) {
        this.pointsQueue = new LinkedBlockingQueue<TimePointEntity>(BUFFER_CAPACITY);
        this.timestampRepository = timestampRepository;
        this.databaseHealthcheck = databaseHealthcheck;
        this.currentBufferSize = 0;
    }

    @Scheduled(fixedRate = 1000)
    public void scheduledWriterToDB() {
            while (!pointsQueue.isEmpty()) {
                try {
                    writeToDB(pointsQueue.peek());
                    TimePointEntity timePoint = pointsQueue.poll();
                    log.debug("    record to DB  /  {}", timePoint);
                } catch (Exception e) {
                }
            }
    }

    private void writeToDB(TimePointEntity point) throws Exception {
        if (state == State.OPEN) {
            if (System.currentTimeMillis() - lastFailureTime > retryTime) {
                state = State.HALF_OPEN;
                log.info("Circuit breaker is HALF_OPEN");
            } else {
                throw new CircuitBreakerOpenException("Circuit breaker is OPEN");
            }
        }

        try {
            timestampRepository.save(point);
            log.debug("Запись данных в БД: {}", point);
            onSuccess();
        } catch (Exception e) {
            onFailure();
            throw e;
        }
    }

    private void onSuccess() {
        failureCount = 0;
        if (state == State.HALF_OPEN) {
            successCount++;
            if (successCount >= successThreshold) {
                state = State.CLOSED;
                log.info("Circuit breaker is {}", state);
                successCount = 0;
            }
        }
    }

    private void onFailure() {
        failureCount++;
        lastFailureTime = System.currentTimeMillis();

        if (failureCount >= failureThreshold) {
            state = State.OPEN;
//            log.info("Circuit breaker is OPEN");
        } else if (state == State.HALF_OPEN) {
            state = State.OPEN;
//            log.info("Circuit breaker is OPEN");
        }
        log.info("Circuit breaker is {}", state);
    }


    public void put(TimePointEntity point) {
        if (pointsQueue.offer(point)) {
            log.debug("Запись данных в буфер: {}", point);
        } else {
            log.warn("Буфер переполнен! Данные потеряны: {}", point);
        }

        final int differenceSize = pointsQueue.size() - currentBufferSize;
        if (Math.abs(differenceSize) > WARNING_DIFFERENCE_BUFFER_SIZE - 1) {
            currentBufferSize = pointsQueue.size();
            if (differenceSize > 0) {
                log.warn("Соединение с БД медленное или БД настолько загружена, что " +
                        "запись в нее забирает достаточно много времени.");
                log.info("Размер буфера увеличился до {} (записей). Если превысит {}, то потеряем данные.",
                        currentBufferSize, BUFFER_CAPACITY);
            }
        }
    }

    private static class CircuitBreakerOpenException extends RuntimeException {
        public CircuitBreakerOpenException(String message) {
        }
    }
}
