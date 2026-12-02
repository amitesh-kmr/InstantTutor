package com.instanttutor.repository;

import com.instanttutor.domain.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    Optional<Booking> findByIdempotencyKey(String idempotencyKey);

    List<Booking> findByParentIdOrderByCreatedAtDesc(UUID parentId);

    @Query("""
            select case when count(b) > 0 then true else false end
            from Booking b
            where b.tutor.id = :tutorId
              and b.status in (com.instanttutor.domain.BookingStatus.ASSIGNED,
                               com.instanttutor.domain.BookingStatus.CONFIRMED,
                               com.instanttutor.domain.BookingStatus.IN_PROGRESS)
              and b.startTime < :endTime
              and b.endTime > :startTime
            """)
    boolean hasOverlap(@Param("tutorId") UUID tutorId,
                       @Param("startTime") Instant startTime,
                       @Param("endTime") Instant endTime);

    @Query("""
            select b from Booking b
            where b.tutor.id = :tutorId
              and b.id <> :bookingId
              and b.status in (com.instanttutor.domain.BookingStatus.ASSIGNED,
                               com.instanttutor.domain.BookingStatus.CONFIRMED,
                               com.instanttutor.domain.BookingStatus.IN_PROGRESS)
              and b.startTime < :endTime
              and b.endTime > :startTime
            """)
    java.util.List<Booking> findOverlappingExcludingId(@Param("tutorId") UUID tutorId,
                                                       @Param("startTime") Instant startTime,
                                                       @Param("endTime") Instant endTime,
                                                       @Param("bookingId") UUID bookingId);
}
