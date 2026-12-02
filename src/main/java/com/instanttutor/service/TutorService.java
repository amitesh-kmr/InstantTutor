package com.instanttutor.service;

import com.instanttutor.domain.Tutor;
import com.instanttutor.domain.TutorAvailability;
import com.instanttutor.domain.User;
import com.instanttutor.dto.AvailabilityRequest;
import com.instanttutor.dto.TutorRequest;
import com.instanttutor.repository.AvailabilityRepository;
import com.instanttutor.repository.TutorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TutorService {
    private final TutorRepository tutors;
    private final AvailabilityRepository availability;

    @Transactional
    public Tutor register(User user, TutorRequest request) {
        if (!"TUTOR".equals(user.getRole().name()))
            throw new IllegalArgumentException("Tutor role is required");
        if (tutors.findByUserId(user.getId()).isPresent())
            throw new IllegalArgumentException("Tutor profile already exists");
        if (request.latitude() < -90 || request.latitude() > 90 ||
            request.longitude() < -180 || request.longitude() > 180)
            throw new IllegalArgumentException("Invalid coordinates");
        if (request.radiusKm() < 1 || request.radiusKm() > 500)
            throw new IllegalArgumentException("Radius must be between 1 and 500 km");
        Tutor tutor = new Tutor();
        tutor.setUser(user);
        tutor.setSubject(request.subject().trim());
        tutor.setHourlyRate(request.hourlyRate());
        tutor.setLatitude(request.latitude());
        tutor.setLongitude(request.longitude());
        tutor.setRadiusKm(request.radiusKm());
        tutor.setApproved(true); // MVP auto-approval; production should require admin moderation
        return tutors.save(tutor);
    }

    @Transactional
    public TutorAvailability addAvailability(User user, AvailabilityRequest request) {
        if (!"TUTOR".equals(user.getRole().name()))
            throw new IllegalArgumentException("Tutor role is required");
        if (!request.endTime().isAfter(request.startTime()))
            throw new IllegalArgumentException("End time must be after start time");
        Tutor tutor = tutors.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Tutor profile is required"));
        TutorAvailability slot = new TutorAvailability();
        slot.setTutor(tutor);
        slot.setStartTime(request.startTime());
        slot.setEndTime(request.endTime());
        return availability.save(slot);
    }

    public List<Tutor> nearby(String subject, double latitude, double longitude, double radiusKm) {
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180)
            throw new IllegalArgumentException("Invalid coordinates");
        if (radiusKm < 1 || radiusKm > 500)
            throw new IllegalArgumentException("Radius must be between 1 and 500 km");
        return tutors.findNearby(latitude, longitude, radiusKm, subject);
    }
}

