package com.messenger.server.security;

import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import static org.assertj.core.api.Assertions.assertThat;

class BCryptPasswordHasherTest {

    private final PasswordHasher hasher = new BCryptPasswordHasher();

    @Test
    void matches_returnsTrue_forCorrectPassword() {
        String hash = BCrypt.hashpw("password123", BCrypt.gensalt(4));
        assertThat(hasher.matches("password123", hash)).isTrue();
    }

    @Test
    void matches_returnsFalse_forWrongPassword() {
        String hash = BCrypt.hashpw("password123", BCrypt.gensalt(4));
        assertThat(hasher.matches("incorrect", hash)).isFalse();
    }

    @Test
    void matches_returnsFalse_forMalformedHash() {
        assertThat(hasher.matches("password123", "not-a-bcrypt-hash")).isFalse();
    }

    @Test
    void matches_returnsFalse_forNullInputs() {
        assertThat(hasher.matches(null, "$2a$10$abcdefghijklmnopqrstuv")).isFalse();
        assertThat(hasher.matches("password", null)).isFalse();
    }
}
