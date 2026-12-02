package com.instanttutor.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.time.Instant;

public record CreateBookingRequest(
        @NotBlank @Size(max = 100) String childName,
        @NotBlank @Size(max = 100) String subject,
        @DecimalMin("-90") @DecimalMax("90") double latitude,
        @DecimalMin("-180") @DecimalMax("180") double longitude,
        @Future @NotNull Instant startTime,
        @Future @NotNull Instant endTime,
        @Size(max = 100) String idempotencyKey,
        @Min(1) @Max(100) int radiusKm) {

    public CreateBookingRequest {
        if (radiusKm == 0) {
            radiusKm = 2;
        }
    }

    public CreateBookingRequest(String childName, String subject, double latitude, double longitude,
                                Instant startTime, Instant endTime, String idempotencyKey) {
        this(childName, subject, latitude, longitude, startTime, endTime, idempotencyKey, 2);
    }
}
