package com.threadome.tracker.auth;

import jakarta.validation.constraints.NotBlank;

/** THREAD-26: body of POST /api/login. No length rules here: a wrong password is a 401, not a 400. */
public record LoginRequest(
        @NotBlank(message = "is required") String email,
        @NotBlank(message = "is required") String password) {
}