package com.xiaoyan.aiassistant.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordHasherTest {
    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void hashesWithRandomSaltAndVerifiesPassword() {
        String first = hasher.hash("correct horse battery staple");
        String second = hasher.hash("correct horse battery staple");

        assertThat(first).startsWith("pbkdf2$").isNotEqualTo(second);
        assertThat(hasher.matches("correct horse battery staple", first)).isTrue();
        assertThat(hasher.matches("wrong password", first)).isFalse();
    }

    @Test
    void rejectsMalformedOrUnsupportedHash() {
        assertThat(hasher.matches("password", "not-a-hash")).isFalse();
        assertThat(hasher.matches(null, hasher.hash("password"))).isFalse();
    }
}
