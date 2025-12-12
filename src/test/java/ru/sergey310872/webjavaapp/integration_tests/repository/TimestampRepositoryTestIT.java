package ru.sergey310872.webjavaapp.integration_tests.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import ru.sergey310872.webjavaapp.entity.TimePointEntity;
import ru.sergey310872.webjavaapp.repository.TimestampRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("TimestampRepository Integration Tests")
class TimestampRepositoryTestIT {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private TimestampRepository timestampRepository;

    private TimePointEntity testEntity1;
    private TimePointEntity testEntity2;

    @BeforeEach
    void setUp() {
        entityManager.clear();

        testEntity1 = new TimePointEntity(Instant.parse("2024-01-01T10:00:00Z"));
        testEntity2 = new TimePointEntity(Instant.parse("2024-01-01T10:00:01Z"));

        timestampRepository.deleteAll();
    }

    @Test
    @DisplayName("Сохранение и получение timePoint")
    void shouldSaveAndRetrieveTimePoint() {
        TimePointEntity saved = timestampRepository.save(testEntity1);
        entityManager.flush();
        entityManager.clear();

        assertThat(saved.getTimestamp()).isEqualTo(testEntity1.getTimestamp());
        assertThat(saved).isNotNull();

        Optional<TimePointEntity> found = timestampRepository.findById(saved.getTimestamp());
        assertThat(found).isPresent();
        assertThat(found.get().getTimestamp()).isEqualTo(testEntity1.getTimestamp());
    }

    @Test
    @DisplayName("Получение всех timePoint")
    void shouldFindAllTimePoints() {
        timestampRepository.save(testEntity1);
        timestampRepository.save(testEntity2);
        entityManager.flush();
        entityManager.clear();

        List<TimePointEntity> all = timestampRepository.findAll();

        assertThat(all)
                .hasSize(2)
                .extracting(TimePointEntity::getTimestamp)
                .containsExactlyInAnyOrder(
                        testEntity1.getTimestamp(),
                        testEntity2.getTimestamp()
                );
    }

    @Test
    @DisplayName("Удаление элемента из репозитория (БД).")
    void shouldDeleteTimePoint() {
        timestampRepository.save(testEntity1);
        entityManager.flush();

        assertThat(timestampRepository.count()).isEqualTo(1);

        timestampRepository.delete(testEntity1);
        entityManager.flush();

        assertThat(timestampRepository.count()).isZero();
    }

    @Test
    @DisplayName("Получение timePoints в хронологическом порядке.")
    void shouldRetrieveInChronologicalOrder() {
        TimePointEntity late = new TimePointEntity(Instant.parse("2024-01-01T10:00:10Z"));
        TimePointEntity early = new TimePointEntity(Instant.parse("2024-01-01T10:00:00Z"));
        TimePointEntity middle = new TimePointEntity(Instant.parse("2024-01-01T10:00:05Z"));

        timestampRepository.saveAll(List.of(late, early, middle));
        entityManager.flush();
        entityManager.clear();

        List<TimePointEntity> all = timestampRepository.findAll();

        assertThat(all)
                .hasSize(3)
                .extracting(TimePointEntity::getTimestamp)
                .contains(late.getTimestamp(), early.getTimestamp(), middle.getTimestamp());
    }

    @Test
    @DisplayName("Репозиторий должен быть пуст, после удаления всех элементов.")
    void shouldBeEmptyAfterDeleteAll() {
        timestampRepository.saveAll(List.of(testEntity1, testEntity2));
        entityManager.flush();
        assertThat(timestampRepository.count()).isEqualTo(2);

        timestampRepository.deleteAll();
        entityManager.flush();

        assertThat(timestampRepository.count()).isZero();
        assertThat(timestampRepository.findAll()).isEmpty();
    }
}