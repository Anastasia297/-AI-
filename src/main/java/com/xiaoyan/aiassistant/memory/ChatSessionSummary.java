package com.xiaoyan.aiassistant.memory;

import java.time.LocalDateTime;

public record ChatSessionSummary(String sessionId, String title, int messageCount, LocalDateTime lastMessageAt) {
}
