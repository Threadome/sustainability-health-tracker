package com.threadome.tracker.auth;

/**
 * Thrown for a wrong password or an unknown email; mapped to HTTP 401.
 * Both cases use the same message so the API does not reveal which emails have accounts.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Email or password is incorrect.");
    }
}