package com.messenger.server.service;

import com.messenger.server.repository.UserRepository;
import com.messenger.server.security.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * Verifies a (username, password) tuple against the hash stored in the user
 * catalogue. Hashing algorithm is provided as a {@link PasswordHasher}
 * strategy so the service can be tested in isolation.
 */
public final class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository users;
    private final PasswordHasher hasher;

    public AuthService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    public boolean authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null) {
            return false;
        }
        Optional<String> hash = users.findPasswordHash(username);
        if (hash.isEmpty()) {
            log.info("Auth failed: unknown user '{}'", username);
            return false;
        }
        boolean ok = hasher.matches(password, hash.get());
        if (!ok) {
            log.info("Auth failed: bad password for '{}'", username);
        }
        return ok;
    }
}
