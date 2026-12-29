package com.xiaoyan.aiassistant.auth;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {
    private final UserMapper mapper = mock(UserMapper.class);
    private final PasswordHasher hasher = new PasswordHasher();
    private final UserService service = new UserService(mapper, hasher);

    @Test
    void registrationStoresNormalizedUsernameAndPasswordHash() {
        when(mapper.findByUsername("alice")).thenReturn(null);

        service.register(" alice ", "a-long-password");

        verify(mapper).insert(org.mockito.ArgumentMatchers.argThat(user ->
                "alice".equals(user.getUsername())
                        && user.getPasswordHash().startsWith("pbkdf2$")
                        && !user.getPasswordHash().contains("a-long-password")));
    }

    @Test
    void rejectsDuplicateAndReservedDefaultAccounts() {
        when(mapper.findByUsername("alice")).thenReturn(new AppUser());
        assertThatThrownBy(() -> service.register("alice", "a-long-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("已存在");
        assertThatThrownBy(() -> service.register("default", "a-long-password"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("保留");
    }

    @Test
    void authenticatesOnlyWithTheStoredHash() {
        AppUser user = new AppUser();
        user.setUsername("alice");
        user.setPasswordHash(hasher.hash("a-long-password"));
        when(mapper.findByUsername("alice")).thenReturn(user);

        assertThat(service.authenticate("alice", "a-long-password")).isTrue();
        assertThat(service.authenticate("alice", "wrong-password")).isFalse();
        assertThat(service.authenticate("default", "anything")).isFalse();
    }
}
