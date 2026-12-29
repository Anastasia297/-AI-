package com.xiaoyan.aiassistant.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService {
    private static final String LEGACY_DEFAULT_USERNAME = "default";

    private final UserMapper userMapper;
    private final PasswordHasher passwordHasher;

    public void register(String username, String password) {
        if (!StringUtils.hasText(username) || username.trim().length() < 3 || username.trim().length() > 120) {
            throw new IllegalArgumentException("用户名长度必须为 3 到 120 个字符");
        }
        if (LEGACY_DEFAULT_USERNAME.equalsIgnoreCase(username.trim())) {
            throw new IllegalArgumentException("该用户名为系统保留名称");
        }
        if (password == null || password.length() < 8) {
            throw new IllegalArgumentException("密码至少需要 8 个字符");
        }
        String normalizedUsername = username.trim();
        if (userMapper.findByUsername(normalizedUsername) != null) {
            throw new IllegalArgumentException("用户名已存在");
        }

        AppUser user = new AppUser(null, normalizedUsername, passwordHasher.hash(password), LocalDateTime.now());
        userMapper.insert(user);
    }

    public boolean authenticate(String username, String password) {
        if (!StringUtils.hasText(username) || password == null || LEGACY_DEFAULT_USERNAME.equalsIgnoreCase(username.trim())) {
            return false;
        }
        AppUser user = userMapper.findByUsername(username.trim());
        return user != null && passwordHasher.matches(password, user.getPasswordHash());
    }

    public boolean usernameExists(String username) {
        return userMapper.findByUsername(username) != null;
    }
}
