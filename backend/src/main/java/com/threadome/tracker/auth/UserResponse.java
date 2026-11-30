package com.threadome.tracker.auth;

import java.time.Instant;

/** What the API sends back about a user. It never includes the password hash. */
public record UserResponse(Long id, String email, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getCreatedAt());
    }
}