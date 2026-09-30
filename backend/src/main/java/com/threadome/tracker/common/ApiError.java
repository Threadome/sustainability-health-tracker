package com.threadome.tracker.common;

import java.util.List;

/** Standard error body: {"error": "short message", "details": ["field-level message", ...]}. */
public record ApiError(String error, List<String> details) {

    public static ApiError of(String error) {
        return new ApiError(error, List.of());
    }
}
