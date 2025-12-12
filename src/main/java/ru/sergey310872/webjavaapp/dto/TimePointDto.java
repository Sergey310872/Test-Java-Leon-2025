package ru.sergey310872.webjavaapp.dto;

import lombok.Data;
import java.time.Instant;

@Data
public class TimePointDto {
    private Instant timestamp;

    public TimePointDto(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
