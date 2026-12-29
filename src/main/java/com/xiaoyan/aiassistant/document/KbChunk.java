package com.xiaoyan.aiassistant.document;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
// 数据库中的知识库 chunk 实体。
public class KbChunk {
    private Long id;
    private Long documentId;
    private String userId;
    private String source;
    private String vectorId;
    private Integer chunkIndex;
    private String title;
    private String sectionPath;
    private String content;
    private Integer tokenEstimate;
    private LocalDateTime createdAt;

    public KbChunk(Long id, Long documentId, String vectorId, Integer chunkIndex, String title,
                   String sectionPath, String content, Integer tokenEstimate, LocalDateTime createdAt) {
        this(id, documentId, null, null, vectorId, chunkIndex, title, sectionPath, content, tokenEstimate, createdAt);
    }

    public KbChunk(Long id, Long documentId, String userId, String vectorId, Integer chunkIndex, String title,
                   String sectionPath, String content, Integer tokenEstimate, LocalDateTime createdAt) {
        this(id, documentId, userId, null, vectorId, chunkIndex, title, sectionPath, content, tokenEstimate, createdAt);
    }
}

