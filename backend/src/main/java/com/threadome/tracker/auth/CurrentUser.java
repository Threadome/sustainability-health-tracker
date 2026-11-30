package com.threadome.tracker.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** THREAD-27: reads the logged-in user's id from the session that AuthController started. */
public final class CurrentUser {

    private CurrentUser() {}

    /** The logged-in user's id, or NotLoggedInException (HTTP 401) when nobody is logged in. */
    public static long requireId(HttpServletRequest request) {
        HttpSession session = request.getSession(false); // false: don't create a session just to look
        Object userId = session == null ? null : session.getAttribute(AuthController.SESSION_USER_ID);
        if (!(userId instanceof Long id)) {
            throw new NotLoggedInException();
        }
        return id;
    }
}