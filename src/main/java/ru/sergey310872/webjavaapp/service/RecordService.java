package ru.sergey310872.webjavaapp.service;

import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    public RecordService(TimestampRepository timestampRepository) {
        this.timestampRepository = timestampRepository;
    }

    public List<TimePointDto> getTimePoints() {
        List<TimePointEntity> timePointEntities = timestampRepository.findAll();
        timePointEntities = (timePointEntities == null) ? Collections.emptyList() : timePointEntities;
        return timePointEntities.stream().map(r -> new TimePointDto(r.getTimestamp())).collect(Collectors.toList());
    }
}
