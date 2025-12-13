package ru.sergey310872.webjavaapp.service;


import com.zaxxer.hikari.HikariDataSource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Data
@Service
public class DatabaseHealthcheckJDBC {
    public static final Integer HEALTH_CHECK_PERIOD = 5;

    private volatile boolean databaseAvailable;
    private LocalDateTime lastCheckTime;
    private final ScheduledExecutorService executor;
    @Value("${spring.datasource.url}")
    private String url;
    @Value("${spring.datasource.username}")
    private String username;
    @Value("${spring.datasource.password}")
    private String password;

    public DatabaseHealthcheckJDBC() {
        this.databaseAvailable = true;
        this.lastCheckTime = LocalDateTime.now();
        this.executor = new ScheduledThreadPoolExecutor(1);

//        startHealthCheckMonitoringJDBC();
    }

    private void startHealthCheckMonitoringJDBC() {
        executor.scheduleAtFixedRate(() -> {
        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            Statement statement = connection.createStatement();
                try {
                    long startTime = System.nanoTime(); //System.currentTimeMillis();  //System.nanoTime();
                    ResultSet resultSet = statement.executeQuery("SELECT 1");
                    long endTime = System.nanoTime();
                    System.out.println("Connected to the database successfully: " +
                            (endTime - startTime));
                } catch (SQLException e) {
                    throw new RuntimeException(e);
                }
        } catch (SQLException e) {
            System.out.println("     False connections to the database successfully: "
//                            + (System.currentTimeMillis() - startTime)
                            );
        }
        }, 2, HEALTH_CHECK_PERIOD, TimeUnit.SECONDS);
    }
}
