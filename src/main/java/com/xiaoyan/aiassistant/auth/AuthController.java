package com.xiaoyan.aiassistant.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public AuthResponse register(@RequestBody AuthRequest request, HttpServletRequest servletRequest) {
        userService.register(request.username(), request.password());
        return establishSession(request.username().trim(), servletRequest);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody AuthRequest request, HttpServletRequest servletRequest) {
        if (!userService.authenticate(request.username(), request.password())) {
            throw new UnauthorizedException("用户名或密码错误");
        }
        return establishSession(request.username().trim(), servletRequest);
    }

    @GetMapping("/me")
    public AuthResponse currentUser(HttpSession session) {
        return new AuthResponse(SessionUser.requireUsername(session));
    }

    @PostMapping("/logout")
    public void logout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
    }

    private AuthResponse establishSession(String username, HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(SessionUser.SESSION_ATTRIBUTE, username);
        return new AuthResponse(username);
    }

    public record AuthRequest(String username, String password) {
    }

    public record AuthResponse(String username) {
    }
}
