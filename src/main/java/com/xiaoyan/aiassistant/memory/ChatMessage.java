package com.xiaoyan.aiassistant.memory;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage {
    private Long id;
    private String userId;
    private String sessionId;
    private String role;
    private String content;
    private LocalDateTime createdAt;
}
