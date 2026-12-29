package com.xiaoyan.aiassistant.retrieval;

import com.xiaoyan.aiassistant.config.AppProperties;
import com.xiaoyan.aiassistant.document.DocumentMapper;
import com.xiaoyan.aiassistant.document.KbChunk;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KnowledgeIndexBootstrapTest {
    private final DocumentMapper mapper = mock(DocumentMapper.class);
    private final Bm25Service bm25 = mock(Bm25Service.class);
    private final VectorStoreService vectors = mock(VectorStoreService.class);

    @Test
    void restoresBm25AndInMemoryVectorsFromReadyChunks() throws Exception {
        AppProperties properties = new AppProperties();
        List<KbChunk> chunks = List.of(new KbChunk());
        when(mapper.findReadyChunks()).thenReturn(chunks);
        KnowledgeIndexBootstrap bootstrap = new KnowledgeIndexBootstrap(mapper, bm25, vectors, properties);

        bootstrap.run(new DefaultApplicationArguments(new String[0]));

        verify(bm25).rebuild(chunks);
        verify(vectors).reindexKnowledge(chunks);
    }

    @Test
    void leavesPersistentPineconeVectorsUntouched() throws Exception {
        AppProperties properties = new AppProperties();
        properties.getPinecone().setEnabled(true);
        properties.getPinecone().setApiKey("test-api-key");
        when(mapper.findReadyChunks()).thenReturn(List.of());
        KnowledgeIndexBootstrap bootstrap = new KnowledgeIndexBootstrap(mapper, bm25, vectors, properties);

        bootstrap.run(new DefaultApplicationArguments(new String[0]));

        verify(bm25).rebuild(List.of());
        verify(vectors, never()).reindexKnowledge(List.of());
    }
}
