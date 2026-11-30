package com.threadome.tracker.auth;

/** Thrown when a request needs a logged-in user but there is none; mapped to HTTP 401. */
public class NotLoggedInException extends RuntimeException {

    public NotLoggedInException() {
        super("You are not logged in.");
    }
}
