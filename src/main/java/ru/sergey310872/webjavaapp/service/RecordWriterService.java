package ru.sergey310872.webjavaapp.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;

import java.time.LocalDateTime;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Slf4j
@Service
@EnableScheduling
public class RecordWriterService {
    public static final Integer BUFFER_CAPACITY = 10000;
    public static final Integer WARNING_DIFFERENCE_BUFFER_SIZE = 10;

    private final TimestampRepository timestampRepository;
    private final BlockingQueue<TimePointEntity> pointsQueue;
    private final DatabaseHealthcheck databaseHealthcheck;
    private Integer currentBufferSize;

    @Autowired
    public RecordWriterService(TimestampRepository timestampRepository, DatabaseHealthcheck databaseHealthcheck) {
        this.pointsQueue = new LinkedBlockingQueue<TimePointEntity>(BUFFER_CAPACITY);
        this.timestampRepository = timestampRepository;
        this.databaseHealthcheck = databaseHealthcheck;
        this.currentBufferSize = 0;
    }

    @Scheduled(fixedRate = 1000)
    public void scheduledWriterToDB() {
        if (databaseHealthcheck.isDatabaseAvailable()) {
            while (!pointsQueue.isEmpty()) {
                try {
                    writeToDB(pointsQueue.peek());
                    pointsQueue.poll();
//                    System.out.println("    record to DB  / " + pointsQueue.poll().getTimestamp());
                } catch (Exception e) {
                    log.debug("-Разорвано соединение с БД в {}", LocalDateTime.now());
                    log.warn("-Произошел сбой. Запись в БД временно недоступна: {}", e.getMessage());
                }
            }
        }
    }

    private void writeToDB(TimePointEntity point) {
        timestampRepository.save(point);
        log.debug("Запись данных в БД: {}", point);
    }

    public void put(TimePointEntity point) {
        if (pointsQueue.offer(point)) {
            log.debug("Запись данных в буфер: {}", point);
        } else {
            log.warn("Буфер переполнен! Данные потеряны: {}", point);
        }

        final int differenceSize = pointsQueue.size() - currentBufferSize;
        if (Math.abs(differenceSize) > WARNING_DIFFERENCE_BUFFER_SIZE) {
            currentBufferSize = pointsQueue.size();
            if (differenceSize > 0) {
                log.warn("Соединение с БД медленное или БД настолько загружена, что" +
                        "запись в нее забирает достаточно много времени.");
                log.info("Размер буфера увеличился до {} (записей). Если превысит {}, то потеряем данные.",
                        currentBufferSize, BUFFER_CAPACITY);
            }
        }
    }
}
