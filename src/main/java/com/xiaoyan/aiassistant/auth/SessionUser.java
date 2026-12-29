package com.xiaoyan.aiassistant.auth;

import jakarta.servlet.http.HttpSession;

public final class SessionUser {
    public static final String SESSION_ATTRIBUTE = "xiaoyanUserId";

    private SessionUser() {
    }

    public static String requireUsername(HttpSession session) {
        Object username = session == null ? null : session.getAttribute(SESSION_ATTRIBUTE);
        if (!(username instanceof String value) || value.isBlank()) {
            throw new UnauthorizedException("请先登录");
        }
        return value;
    }
}
