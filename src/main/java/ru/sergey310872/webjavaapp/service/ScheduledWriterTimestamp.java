package ru.sergey310872.webjavaapp.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;

import java.time.Instant;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class ScheduledWriterTimestamp {
    private final RecordCircuitBreakerWriterService recordWriterService;
    private final ScheduledExecutorService executor;

    @Autowired
    public ScheduledWriterTimestamp(RecordCircuitBreakerWriterService recordWriterService) {
        this.recordWriterService = recordWriterService;
        this.executor = new ScheduledThreadPoolExecutor(1);

        startTimestampGeneration();
    }

    private void startTimestampGeneration() {
        executor.scheduleAtFixedRate(() -> {
            final Instant instant = Instant.now();
            final TimePointEntity timePointEntity = new TimePointEntity(instant);
            recordWriterService.put(timePointEntity);
            log.debug("Write to buffer: {}", instant.toString());
        }, 2, 1, TimeUnit.SECONDS);
    }
}
