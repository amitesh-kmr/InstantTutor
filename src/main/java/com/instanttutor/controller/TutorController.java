package com.instanttutor.controller;

import com.instanttutor.domain.User;
import com.instanttutor.dto.AvailabilityRequest;
import com.instanttutor.dto.TutorRequest;
import com.instanttutor.service.TutorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TutorController {
    private final TutorService tutors;

    @PostMapping("/tutor/profile")
    public Object profile(@AuthenticationPrincipal User user, @Valid @RequestBody TutorRequest request) {
        if (user.getRole() != com.instanttutor.domain.Role.TUTOR)
            throw new IllegalArgumentException("Tutor role is required");
        return tutors.register(user, request);
    }

    @PostMapping("/tutor/availability")
    public Object availability(@AuthenticationPrincipal User user,
                               @Valid @RequestBody AvailabilityRequest request) {
        if (user.getRole() != com.instanttutor.domain.Role.TUTOR)
            throw new IllegalArgumentException("Tutor role is required");
        return tutors.addAvailability(user, request);
    }

    @GetMapping("/tutors/nearby")
    public Object nearby(@RequestParam String subject,
                         @RequestParam double latitude,
                         @RequestParam double longitude,
                         @RequestParam(defaultValue="2") double radiusKm) {
        return tutors.nearby(subject, latitude, longitude, radiusKm);
    }
}

