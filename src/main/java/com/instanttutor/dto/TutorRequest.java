package com.instanttutor.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import java.math.BigDecimal;

public record TutorRequest(
        @NotBlank String subject,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal hourlyRate,
        @Min(-90) @Max(90) double latitude,
        @Min(-180) @Max(180) double longitude,
        @Min(1) @Max(500) int radiusKm) {}
