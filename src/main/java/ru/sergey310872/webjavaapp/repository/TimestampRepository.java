package ru.sergey310872.webjavaapp.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;

import java.time.Instant;

@Repository
public interface TimestampRepository extends JpaRepository<TimePointEntity, Instant> {
}
