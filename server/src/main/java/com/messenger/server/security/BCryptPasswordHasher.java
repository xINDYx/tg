package com.messenger.server.security;

import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * BCrypt-backed {@link PasswordHasher}. The hashes themselves are produced by
 * Postgres' {@code pgcrypto} during the seed migration, so password material
 * never appears in the application source tree.
 */
public final class BCryptPasswordHasher implements PasswordHasher {

    private static final Logger log = LoggerFactory.getLogger(BCryptPasswordHasher.class);

    @Override
    public boolean matches(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) return false;
        try {
            return BCrypt.checkpw(rawPassword, storedHash);
        } catch (IllegalArgumentException e) {
            log.warn("Stored hash is not bcrypt-formatted: {}", e.getMessage());
            return false;
        }
    }
}
