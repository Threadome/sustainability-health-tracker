package com.threadome.tracker.auth;

/** Thrown when someone registers with an email that already has an account; mapped to HTTP 409. */
public class EmailAlreadyUsedException extends RuntimeException {

    public EmailAlreadyUsedException() {
        super("An account with this email already exists.");
    }
}