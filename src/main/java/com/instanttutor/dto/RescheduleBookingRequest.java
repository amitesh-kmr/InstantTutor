package com.instanttutor.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record RescheduleBookingRequest(
        @Future @NotNull Instant startTime,
        @Future @NotNull Instant endTime) {}

