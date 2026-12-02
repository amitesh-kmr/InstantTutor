package com.instanttutor.controller;

import com.instanttutor.domain.User;
import com.instanttutor.dto.CreateBookingRequest;
import com.instanttutor.dto.RescheduleBookingRequest;
import com.instanttutor.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookings;

    @PostMapping
    public Object create(@AuthenticationPrincipal User user,
                         @Valid @RequestBody CreateBookingRequest request) {
        if (user.getRole() != com.instanttutor.domain.Role.PARENT)
            throw new IllegalArgumentException("Only parents can create bookings");
        return bookings.create(user, request);
    }

    @PostMapping("/check-availability")
    public Object checkAvailability(@AuthenticationPrincipal User user,
                                    @Valid @RequestBody CreateBookingRequest request) {
        if (user.getRole() != com.instanttutor.domain.Role.PARENT)
            throw new IllegalArgumentException("Only parents can check booking availability");
        return bookings.checkAvailability(request);
    }

    @GetMapping("/my")
    public Object myBookings(@AuthenticationPrincipal User user) {
        if (user.getRole() != com.instanttutor.domain.Role.PARENT)
            throw new IllegalArgumentException("Only parents can view their bookings");
        return bookings.forParent(user);
    }

    @PostMapping("/{id}/confirm")
    public Object confirm(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return bookings.confirm(user, id);
    }

    @PostMapping("/{id}/reschedule")
    public Object reschedule(@AuthenticationPrincipal User user,
                             @PathVariable UUID id,
                             @Valid @RequestBody RescheduleBookingRequest request) {
        return bookings.reschedule(user, id, request);
    }

    @PostMapping("/{id}/cancel")
    public Object cancel(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return bookings.cancel(user, id);
    }
}
