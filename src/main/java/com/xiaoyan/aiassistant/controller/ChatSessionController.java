package com.xiaoyan.aiassistant.controller;

import com.xiaoyan.aiassistant.auth.SessionUser;
import com.xiaoyan.aiassistant.memory.ChatMessage;
import com.xiaoyan.aiassistant.memory.ChatSessionService;
import com.xiaoyan.aiassistant.memory.ChatSessionSummary;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class ChatSessionController {
    private final ChatSessionService chatSessionService;

    @GetMapping
    public List<ChatSessionSummary> list(HttpSession session) {
        return chatSessionService.list(SessionUser.requireUsername(session));
    }

    @GetMapping("/{sessionId}")
    public List<ChatMessage> resume(@PathVariable String sessionId, HttpSession session) {
        return chatSessionService.resume(SessionUser.requireUsername(session), sessionId);
    }

    @DeleteMapping("/{sessionId}")
    public void delete(@PathVariable String sessionId, HttpSession session) {
        chatSessionService.delete(SessionUser.requireUsername(session), sessionId);
    }
}
