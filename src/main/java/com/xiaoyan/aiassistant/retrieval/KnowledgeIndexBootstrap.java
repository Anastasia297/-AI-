package com.xiaoyan.aiassistant.retrieval;

import com.xiaoyan.aiassistant.config.AppProperties;
import com.xiaoyan.aiassistant.document.DocumentMapper;
import com.xiaoyan.aiassistant.document.KbChunk;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class KnowledgeIndexBootstrap implements ApplicationRunner {
    private final DocumentMapper documentMapper;
    private final Bm25Service bm25Service;
    private final VectorStoreService vectorStoreService;
    private final AppProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<KbChunk> readyChunks = documentMapper.findReadyChunks();
            bm25Service.rebuild(readyChunks);
            if (!properties.getPinecone().isEnabled()
                    || !StringUtils.hasText(properties.getPinecone().getApiKey())) {
                vectorStoreService.reindexKnowledge(readyChunks);
                log.info("In-memory knowledge index restored with {} chunks", readyChunks.size());
            } else {
                log.info("BM25 index restored with {} chunks; Pinecone index is persistent", readyChunks.size());
            }
        } catch (RuntimeException ex) {
            log.warn("Knowledge index bootstrap failed; the application will continue with the available indexes: {}",
                    ex.getMessage());
        }
    }
}
