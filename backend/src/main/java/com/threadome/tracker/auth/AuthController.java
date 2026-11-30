package com.threadome.tracker.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

/**
 * THREAD-26: register, log in, log out, and "who am I".
 *
 * Logged-in state is kept in a server-side session. The browser only holds the session id,
 * in an HttpOnly cookie (JSESSIONID) that JavaScript cannot read.
 */
@RestController
public class AuthController {

    /** Session attribute that holds the logged-in user's id. THREAD-27 can read it to tie scans to users. */
    public static final String SESSION_USER_ID = "userId";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // 201 and logged in straight away; 409 if the email is taken; 400 if the email or password is invalid
    @PostMapping("/api/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        User user = authService.register(body.email(), body.password());
        startSession(request, user);
        return UserResponse.from(user);
    }

    // 200 and logged in; 401 for a wrong password or unknown email
    @PostMapping("/api/login")
    public UserResponse login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        User user = authService.login(body.email(), body.password());
        startSession(request, user);
        return UserResponse.from(user);
    }

    // 204 whether or not anyone was logged in
    @PostMapping("/api/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    // 200 with the current user, or 401 when not logged in. The React app calls this on page load.
    @GetMapping("/api/me")
    public UserResponse me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object userId = session == null ? null : session.getAttribute(SESSION_USER_ID);
        if (!(userId instanceof Long id)) {
            throw new NotLoggedInException();
        }
        return UserResponse.from(authService.findById(id));
    }

    private static void startSession(HttpServletRequest request, User user) {
        // Throw away any old session and start a fresh one, so a session id
        // someone planted before login can't be reused after it
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        request.getSession(true).setAttribute(SESSION_USER_ID, user.getId());
    }
}