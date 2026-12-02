package com.instanttutor.repository;

import com.instanttutor.domain.TutorAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AvailabilityRepository extends JpaRepository<TutorAvailability, UUID> {
    List<TutorAvailability> findByTutorIdAndAvailableTrueAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
        UUID tutorId, Instant start, Instant end);
}

