package com.grasswatch.backend.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void rejectsInvalidSignup() {
        AuthDto.SignupRequest request = AuthDto.SignupRequest.builder()
                .email("not-an-email")
                .password("short")
                .build();

        assertFalse(validator.validate(request).isEmpty());
    }

    @Test
    void acceptsValidSignup() {
        AuthDto.SignupRequest request = AuthDto.SignupRequest.builder()
                .email("person@example.com")
                .password("long-enough-password")
                .build();

        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsInvalidTargetFields() {
        MonitorTargetDto.Request request = MonitorTargetDto.Request.builder()
                .name(" ")
                .githubId("-invalid-")
                .groupId(-1L)
                .build();

        assertFalse(validator.validate(request).isEmpty());
    }
}
