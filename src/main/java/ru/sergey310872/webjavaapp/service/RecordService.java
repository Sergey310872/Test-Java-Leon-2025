package ru.sergey310872.webjavaapp.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Service;
import ru.sergey310872.webjavaapp.dto.TimePointDto;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RecordService {
    private final TimestampRepository timestampRepository;
    private final DatabaseHealthcheck databaseHealthcheck;

    @Autowired
    public RecordService(TimestampRepository timestampRepository, DatabaseHealthcheck databaseHealthcheck) {
        this.timestampRepository = timestampRepository;
        this.databaseHealthcheck = databaseHealthcheck;
    }

    public List<TimePointDto> getTimePoints() {
        if (!databaseHealthcheck.isDatabaseAvailable()) {
            throw new DataAccessResourceFailureException("База данных временно недоступна.");
        }
        List<TimePointEntity> timePointEntities = timestampRepository.findAll();
        timePointEntities = timePointEntities == null ? Collections.emptyList() : timePointEntities;
        return timePointEntities.stream().map(r -> new TimePointDto(r.getTimestamp())).collect(Collectors.toList());
    }
}
