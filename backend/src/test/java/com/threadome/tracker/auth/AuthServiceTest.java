package com.threadome.tracker.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// THREAD-26 unit tests: the database is faked with Mockito, the BCrypt hashing is real
class AuthServiceTest {

    private UserRepository userRepository;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));
        authService = new AuthService(userRepository, passwordEncoder);
    }

    @Test
    void register_savesBcryptHashNotThePlainPassword() {
        authService.register("ana@example.com", "correct-horse");

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(saved.capture());
        String hash = saved.getValue().getPasswordHash();
        assertThat(hash).isNotEqualTo("correct-horse").startsWith("$2");
        assertThat(passwordEncoder.matches("correct-horse", hash)).isTrue();
    }

    @Test
    void register_storesEmailTrimmedAndLowerCase() {
        User user = authService.register("  Ana@Example.COM ", "correct-horse");

        assertThat(user.getEmail()).isEqualTo("ana@example.com");
    }

    @Test
    void register_duplicateEmail_isRejected() {
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register("ANA@example.com", "correct-horse"))
                .isInstanceOf(EmailAlreadyUsedException.class)
                .hasMessage("An account with this email already exists.");
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void login_correctPassword_succeeds() {
        User ana = new User("ana@example.com", passwordEncoder.encode("correct-horse"));
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(ana));

        assertThat(authService.login("Ana@example.com", "correct-horse")).isSameAs(ana);
    }

    @Test
    void login_wrongPassword_isRejected() {
        User ana = new User("ana@example.com", passwordEncoder.encode("correct-horse"));
        when(userRepository.findByEmail("ana@example.com")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> authService.login("ana@example.com", "wrong-password"))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Email or password is incorrect.");
    }

    @Test
    void login_unknownEmail_isRejectedWithTheSameMessage() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("nobody@example.com", "correct-horse"))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Email or password is incorrect.");
    }
}