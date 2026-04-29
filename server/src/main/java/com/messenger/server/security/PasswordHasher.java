package com.messenger.server.security;

/**
 * Strategy for verifying a clear-text password against a stored hash.
 *
 * <p>Authentication uses this abstraction instead of calling BCrypt directly so
 * the algorithm can be swapped (or stubbed in tests) without touching service
 * code.
 */
public interface PasswordHasher {

    /**
     * @return true iff {@code rawPassword} matches {@code storedHash}.
     *         Implementations must return false (not throw) for malformed
     *         hashes — callers treat that as "credentials rejected".
     */
    boolean matches(String rawPassword, String storedHash);
}
