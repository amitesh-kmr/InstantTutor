package com.instanttutor.service;

import com.instanttutor.domain.*;
import com.instanttutor.dto.CreateBookingRequest;
import com.instanttutor.dto.RescheduleBookingRequest;
import com.instanttutor.repository.AvailabilityRepository;
import com.instanttutor.repository.BookingRepository;
import com.instanttutor.repository.TutorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookingService {
    private final BookingRepository bookings;
    private final TutorRepository tutors;
    private final AvailabilityRepository availability;
    private final SimpMessagingTemplate messaging;

    @Transactional
    public Booking create(User parent, CreateBookingRequest request) {
        if (parent.getRole() != Role.PARENT)
            throw new IllegalArgumentException("Parent role is required");
        if (request.latitude() < -90 || request.latitude() > 90 ||
            request.longitude() < -180 || request.longitude() > 180)
            throw new IllegalArgumentException("Invalid coordinates");
        if (request.idempotencyKey() != null) {
            var existing = bookings.findByIdempotencyKey(request.idempotencyKey());
            if (existing.isPresent()) return existing.get();
        }
        if (!request.endTime().isAfter(request.startTime()))
            throw new IllegalArgumentException("End time must be after start time");

        var availabilityCheck = checkAvailability(request);
        if (!Boolean.TRUE.equals(availabilityCheck.get("available")))
            throw new IllegalArgumentException(String.valueOf(availabilityCheck.get("message")));

        Booking booking = new Booking();
        booking.setParent(parent);
        booking.setChildName(request.childName().trim());
        booking.setSubject(request.subject().trim());
        booking.setLatitude(request.latitude());
        booking.setLongitude(request.longitude());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setIdempotencyKey(request.idempotencyKey());

        for (Tutor tutor : tutors.findNearby(request.latitude(), request.longitude(),
                request.radiusKm(), request.subject())) {
            boolean available = availability.findByTutorIdAndAvailableTrueAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
                    tutor.getId(), request.startTime(), request.endTime()).stream().findAny().isPresent();
            if (!available || bookings.hasOverlap(tutor.getId(), request.startTime(), request.endTime())) continue;

            booking.setTutor(tutor);
            booking.setStatus(BookingStatus.ASSIGNED);
            double hours = Duration.between(request.startTime(), request.endTime()).toMinutes() / 60.0;
            booking.setAmount(tutor.getHourlyRate().multiply(BigDecimal.valueOf(hours)));
            bookings.save(booking);
            messaging.convertAndSendToUser(tutor.getUser().getEmail(), "/queue/bookings", booking);
            messaging.convertAndSendToUser(parent.getEmail(), "/queue/bookings", booking);
            return booking;
        }

        booking.setStatus(BookingStatus.REQUESTED);
        bookings.save(booking);
        return booking;
    }

    @Transactional
    public Booking reschedule(User parent, java.util.UUID bookingId, RescheduleBookingRequest request) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        if (!booking.getParent().getId().equals(parent.getId()))
            throw new IllegalArgumentException("Not authorized");
        if (booking.getStatus() == BookingStatus.CANCELLED ||
            booking.getStatus() == BookingStatus.COMPLETED ||
            booking.getStatus() == BookingStatus.EXPIRED ||
            booking.getStatus() == BookingStatus.IN_PROGRESS)
            throw new IllegalArgumentException("This booking cannot be rescheduled");
        if (!request.endTime().isAfter(request.startTime()))
            throw new IllegalArgumentException("End time must be after start time");
        if (booking.getTutor() == null)
            throw new IllegalArgumentException("Cannot reschedule a booking without an assigned tutor");

        Tutor tutor = booking.getTutor();
        boolean available = availability
                .findByTutorIdAndAvailableTrueAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
                        tutor.getId(), request.startTime(), request.endTime())
                .stream().findAny().isPresent();
        if (!available)
            throw new IllegalArgumentException("Tutor is not available at the selected time");

        java.util.List<com.instanttutor.domain.Booking> overlapping = bookings.findOverlappingExcludingId(
                tutor.getId(), request.startTime(), request.endTime(), bookingId);
        if (!overlapping.isEmpty())
            throw new IllegalArgumentException("The selected time overlaps an existing booking");

        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setUpdatedAt(java.time.Instant.now());

        double hours = Duration.between(request.startTime(), request.endTime()).toMinutes() / 60.0;
        booking.setAmount(tutor.getHourlyRate().multiply(BigDecimal.valueOf(hours)));
        Booking saved = bookings.save(booking);
        messaging.convertAndSendToUser(tutor.getUser().getEmail(), "/queue/bookings", saved);
        messaging.convertAndSendToUser(parent.getEmail(), "/queue/bookings", saved);
        return saved;
    }

    @Transactional
    public Booking confirm(User tutorUser, java.util.UUID bookingId) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        Tutor tutor = tutors.findByUserId(tutorUser.getId())
                .orElseThrow(() -> new IllegalArgumentException("Tutor profile required"));
        if (booking.getTutor() == null || !tutor.getId().equals(booking.getTutor().getId()))
            throw new IllegalArgumentException("Not your booking");
        booking.setStatus(BookingStatus.CONFIRMED);
        messaging.convertAndSendToUser(booking.getParent().getEmail(), "/queue/bookings", booking);
        return bookings.save(booking);
    }

    @Transactional
    public Booking cancel(User user, java.util.UUID bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> new IllegalArgumentException("Booking not found"));
        if (!booking.getParent().getId().equals(user.getId()) &&
            (booking.getTutor() == null || !booking.getTutor().getUser().getId().equals(user.getId())))
            throw new IllegalArgumentException("Not authorized");
        if (booking.getStatus() == BookingStatus.CANCELLED)
            throw new IllegalArgumentException("Booking is already cancelled");
        if (booking.getStatus() == BookingStatus.COMPLETED || booking.getStatus() == BookingStatus.EXPIRED)
            throw new IllegalArgumentException("This booking cannot be cancelled");
        if (booking.getStatus() == BookingStatus.IN_PROGRESS)
            throw new IllegalArgumentException("A booking already in progress cannot be cancelled");
        booking.setStatus(BookingStatus.CANCELLED);
        booking.setUpdatedAt(java.time.Instant.now());
        return bookings.save(booking);
    }

    public List<Booking> forParent(User parent) {
        if (parent.getRole() != Role.PARENT)
            throw new IllegalArgumentException("Parent role is required");
        return bookings.findByParentIdOrderByCreatedAtDesc(parent.getId());
    }

    public Map<String, Object> checkAvailability(CreateBookingRequest request) {
        if (request.latitude() < -90 || request.latitude() > 90 ||
            request.longitude() < -180 || request.longitude() > 180)
            throw new IllegalArgumentException("Invalid coordinates");
        if (!request.endTime().isAfter(request.startTime()))
            throw new IllegalArgumentException("End time must be after start time");

        boolean hasNearbyTutor = false;
        boolean hasAvailableTutor = false;
        for (Tutor tutor : tutors.findNearby(request.latitude(), request.longitude(),
                request.radiusKm(), request.subject())) {
            hasNearbyTutor = true;
            boolean available = availability.findByTutorIdAndAvailableTrueAndStartTimeLessThanEqualAndEndTimeGreaterThanEqual(
                    tutor.getId(), request.startTime(), request.endTime()).stream().findAny().isPresent();
            if (!available) continue;
            hasAvailableTutor = true;
            if (!bookings.hasOverlap(tutor.getId(), request.startTime(), request.endTime()))
                return Map.of("available", true, "conflict", false, "message", "Tutor slot is available");
        }

        if (hasAvailableTutor)
            return Map.of("available", false, "conflict", true,
                    "message", "This time overlaps an existing tutor booking");
        if (hasNearbyTutor)
            return Map.of("available", false, "conflict", false,
                    "message", "Nearby tutors are not available at this time");
        return Map.of("available", false, "conflict", false,
                "message", "No nearby tutor is available for this subject and time");
    }
}
