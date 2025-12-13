package ru.sergey310872.webjavaapp.service;

import com.zaxxer.hikari.HikariDataSource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Data
@Service
public class DatabaseHealthcheck {
    public static final Integer HEALTH_CHECK_PERIOD = 5;

    private volatile boolean databaseAvailable;
    private LocalDateTime lastCheckTime;
    private HikariDataSource dataSourceHikari;
    private final ScheduledExecutorService executor;

    @Autowired
    public DatabaseHealthcheck(HikariDataSource dataSourceHikari) {
        this.databaseAvailable = true;
        this.dataSourceHikari = dataSourceHikari;
        this.lastCheckTime = LocalDateTime.now();
        this.executor = new ScheduledThreadPoolExecutor(1);

//        startHealthCheckMonitoring();
    }

    private void startHealthCheckMonitoring() {
        executor.scheduleAtFixedRate(() -> {
            final int connections = dataSourceHikari.getHikariPoolMXBean().getTotalConnections();

            if (connections != 0) {
                if (!databaseAvailable) {
                    databaseAvailable = true;
                    log.info("Соединение установлено !!!");
                }
            } else {
                handleDatabaseUnavailable();
                log.debug("Соединение разорвано: {}", connections);
            }
            lastCheckTime = LocalDateTime.now();
        }, 2, HEALTH_CHECK_PERIOD, TimeUnit.SECONDS);
    }

    public void handleDatabaseUnavailable() {
        if (databaseAvailable) {
            databaseAvailable = false;
            log.error("Потеряно соединение с БД в {}", LocalDateTime.now());
            log.warn("Потеряно соединение с БД. Повторим попытку соединения через 5 секунд.");
        } else {
            log.info("Мы пытаемся восстановить соединение с БД. Повторная попытка будет через 5 секунд.");
        }
    }
}
