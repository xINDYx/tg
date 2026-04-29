package com.messenger.server.service;

import com.messenger.server.repository.InMemoryUserRepository;
import com.messenger.server.security.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthServiceTest {

    /**
     * No-op hasher so we can assert authentication wiring without relying on
     * BCrypt's CPU cost in unit tests.
     */
    private static final PasswordHasher PLAIN_TEXT = String::equals;

    private InMemoryUserRepository repo;
    private AuthService service;

    @BeforeEach
    void setUp() {
        repo = new InMemoryUserRepository().put("alice", "secret");
        service = new AuthService(repo, PLAIN_TEXT);
    }

    @Test
    void authenticate_succeeds_whenHashMatches() {
        assertThat(service.authenticate("alice", "secret")).isTrue();
    }

    @Test
    void authenticate_fails_whenPasswordWrong() {
        assertThat(service.authenticate("alice", "wrong")).isFalse();
    }

    @Test
    void authenticate_fails_whenUserUnknown() {
        assertThat(service.authenticate("bob", "secret")).isFalse();
    }

    @Test
    void authenticate_fails_forBlankUsername() {
        assertThat(service.authenticate("", "secret")).isFalse();
        assertThat(service.authenticate("   ", "secret")).isFalse();
    }

    @Test
    void authenticate_fails_forNullInputs() {
        assertThat(service.authenticate(null, "secret")).isFalse();
        assertThat(service.authenticate("alice", null)).isFalse();
    }

    @Test
    void authenticate_propagatesHasherDecision() {
        AuthService alwaysReject = new AuthService(repo, (raw, hash) -> false);
        assertThat(alwaysReject.authenticate("alice", "secret")).isFalse();

        AuthService alwaysAccept = new AuthService(repo, (raw, hash) -> true);
        assertThat(alwaysAccept.authenticate("alice", "anything")).isTrue();
    }
}
