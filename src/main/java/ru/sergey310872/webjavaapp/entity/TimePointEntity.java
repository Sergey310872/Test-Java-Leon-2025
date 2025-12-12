package ru.sergey310872.webjavaapp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "time_point")
public class TimePointEntity {
    @Id
    @Column(name = "timestamp_value", nullable = false, unique = true)
    private Instant timestamp;
}
