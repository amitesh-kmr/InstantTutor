package com.instanttutor.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateBookingRequestTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsOutOfRangeCoordinates() {
        var request = new CreateBookingRequest("Sam", "Math", 91, 77,
                Instant.now().plusSeconds(3600), Instant.now().plusSeconds(7200), "key");
        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void acceptsValidBookingRequest() {
        var request = new CreateBookingRequest("Sam", "Math", 28.6139, 77.2090,
                Instant.now().plusSeconds(3600), Instant.now().plusSeconds(7200), "key");
        assertTrue(validator.validate(request).isEmpty());
    }
}

