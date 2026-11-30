package com.threadome.tracker.auth;

import org.springframework.mock.web.MockHttpSession;

/** THREAD-27 test helper: make a user and a session that is logged in as them. */
public final class TestUsers {

    // Tests that only need "a logged-in user" don't check passwords, so any BCrypt-shaped value will do
    private static final String UNUSED_HASH = "$2a$10$abcdefghijklmnopqrstuuJ9n0JwJ2c0b6z1H8Kp8iQ1Yq3Yp0Hy.";

    private TestUsers() {}

    public static User create(UserRepository userRepository, String email) {
        return userRepository.save(new User(email, UNUSED_HASH));
    }

    /** Same session attribute AuthController sets on login. */
    public static MockHttpSession loggedInAs(User user) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthController.SESSION_USER_ID, user.getId());
        return session;
    }
}