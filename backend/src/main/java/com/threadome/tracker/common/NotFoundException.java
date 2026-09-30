package com.threadome.tracker.common;

/** Throw from a service or controller when a requested record does not exist; mapped to HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
