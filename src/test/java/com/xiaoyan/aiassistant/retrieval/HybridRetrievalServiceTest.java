package com.xiaoyan.aiassistant.retrieval;

import com.xiaoyan.aiassistant.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class HybridRetrievalServiceTest {
    private final HybridRetrievalService service = new HybridRetrievalService(
            mock(VectorStoreService.class),
            mock(Bm25Service.class),
            new AppProperties(),
            mock(SemanticDeduplicationService.class),
            mock(RerankerService.class));

    @Test
    void fusedScoreUsesRanksOnlyAndLeavesRawScoresSeparate() {
        RetrievalCandidate vectorTop = candidate(1L, 0.99, 0, 1000, "short");

        RetrievalCandidate result = service.fuse(List.of(vectorTop), List.of(), 5).get(0);

        assertThat(result.getFusedScore()).isEqualTo(1.0 / 61);
        assertThat(result.getVectorScore()).isEqualTo(0.99);
    }

    @Test
    void duplicateAppearingInTwoChannelsAccumulatesReciprocalRanks() {
        RetrievalCandidate vectorTop = candidate(1L, 0.95, 0, 0, "shared");
        RetrievalCandidate keywordTop = candidate(1L, 0, 40, 999, "shared");

        RetrievalCandidate result = service.fuse(List.of(vectorTop), List.of(keywordTop), 5).get(0);

        assertThat(result.getFusedScore()).isEqualTo(2.0 / 61);
        assertThat(result.getVectorScore()).isEqualTo(0.95);
        assertThat(result.getKeywordScore()).isEqualTo(40);
    }

    @Test
    void longerChunksReceiveNoUnspecifiedCompletenessBoost() {
        RetrievalCandidate first = candidate(1L, 0.1, 0, 0, "short");
        RetrievalCandidate second = candidate(2L, 0.99, 0, 0, "x".repeat(500));

        assertThat(service.fuse(List.of(first, second), List.of(), 5))
                .extracting(RetrievalCandidate::getChunkId)
                .containsExactly(1L, 2L);
    }

    private RetrievalCandidate candidate(Long id, double vectorScore, double keywordScore,
                                         double fusedScore, String content) {
        return new RetrievalCandidate("v-" + id, 1L, id, "title", "source", content,
                vectorScore, keywordScore, fusedScore);
    }
}
