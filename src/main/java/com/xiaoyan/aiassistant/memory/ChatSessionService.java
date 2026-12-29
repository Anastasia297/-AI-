package com.xiaoyan.aiassistant.memory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatSessionService {
    private static final int RESUME_TURN_LIMIT = 40;
    private final ChatMessageMapper mapper;
    private final ShortTermMemoryService shortTermMemoryService;

    @Transactional
    public void append(String userId, String sessionId, String userMessage, String assistantMessage) {
        LocalDateTime now = LocalDateTime.now();
        mapper.insert(new ChatMessage(null, userId, sessionId, "user", userMessage, now));
        mapper.insert(new ChatMessage(null, userId, sessionId, "assistant", assistantMessage, now));
    }

    public List<ChatSessionSummary> list(String userId) {
        Map<String, List<ChatMessage>> grouped = new LinkedHashMap<>();
        for (ChatMessage message : mapper.findAllByUserId(userId)) {
            grouped.computeIfAbsent(message.getSessionId(), ignored -> new ArrayList<>()).add(message);
        }
        return grouped.entrySet().stream()
                .map(entry -> {
                    List<ChatMessage> messages = entry.getValue();
                    String title = messages.stream()
                            .filter(message -> "user".equals(message.getRole()))
                            .map(ChatMessage::getContent)
                            .findFirst()
                            .orElse("新会话");
                    if (title.length() > 30) {
                        title = title.substring(0, 30) + "…";
                    }
                    return new ChatSessionSummary(
                            entry.getKey(), title, messages.size(), messages.get(messages.size() - 1).getCreatedAt());
                })
                .sorted((left, right) -> right.lastMessageAt().compareTo(left.lastMessageAt()))
                .toList();
    }

    public List<ChatMessage> resume(String userId, String sessionId) {
        List<ChatMessage> messages = mapper.findByUserAndSession(userId, normalizeSessionId(sessionId));
        if (messages.isEmpty()) {
            throw new IllegalArgumentException("会话不存在或无权访问");
        }
        List<ChatTurn> recentTurns = messages.stream()
                .skip(Math.max(0, messages.size() - RESUME_TURN_LIMIT))
                .map(message -> new ChatTurn(message.getRole(), message.getContent()))
                .toList();
        shortTermMemoryService.replace(memoryKey(userId, sessionId), recentTurns);
        return messages;
    }

    public void delete(String userId, String sessionId) {
        String normalizedSessionId = normalizeSessionId(sessionId);
        int deleted = mapper.deleteByUserAndSession(userId, normalizedSessionId);
        if (deleted == 0) {
            throw new IllegalArgumentException("会话不存在或无权删除");
        }
        try {
            shortTermMemoryService.delete(memoryKey(userId, normalizedSessionId));
        } catch (RuntimeException ex) {
            log.warn("Deleted persisted session {}, but Redis cleanup failed: {}", normalizedSessionId, ex.getMessage());
        }
    }

    public static String memoryKey(String userId, String sessionId) {
        return userId.length() + ":" + userId + ":" + sessionId;
    }

    private String normalizeSessionId(String sessionId) {
        if (!StringUtils.hasText(sessionId) || sessionId.length() > 120) {
            throw new IllegalArgumentException("无效的会话 ID");
        }
        return sessionId;
    }
}
