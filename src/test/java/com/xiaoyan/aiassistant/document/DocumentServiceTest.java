package com.xiaoyan.aiassistant.document;

import com.xiaoyan.aiassistant.retrieval.Bm25Service;
import com.xiaoyan.aiassistant.retrieval.VectorStoreService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentServiceTest {
    private final DocumentMapper mapper = mock(DocumentMapper.class);
    private final DocumentTextExtractor extractor = mock(DocumentTextExtractor.class);
    private final Bm25Service bm25 = mock(Bm25Service.class);
    private final DocumentService service = new DocumentService(
            mapper,
            extractor,
            new TextCleaner(),
            mock(DocumentChunkingService.class),
            mock(VectorStoreService.class),
            bm25);

    @Test
    void rejectsEmptyAndUnsupportedUploadsBeforeCreatingRows() {
        assertThatThrownBy(() -> service.upload("alice",
                new MockMultipartFile("file", "guide.pdf", "application/pdf", new byte[0])))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不能为空");
        assertThatThrownBy(() -> service.upload("alice",
                new MockMultipartFile("file", "script.exe", "application/octet-stream", new byte[]{1})))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不支持");
        verify(mapper, org.mockito.Mockito.never()).insertDocument(any());
    }

    @Test
    void recordsParserFailuresAndCleansPartialChunks() throws Exception {
        doAnswer(invocation -> {
            KbDocument document = invocation.getArgument(0);
            document.setId(7L);
            return null;
        }).when(mapper).insertDocument(any(KbDocument.class));
        when(mapper.findReadyChunks()).thenReturn(List.of());
        when(extractor.extract(any())).thenThrow(new IOException("bad PDF"));
        MockMultipartFile file = new MockMultipartFile("file", "guide.pdf", "application/pdf", new byte[]{1, 2});

        DocumentUploadResponse result = service.upload("alice", file);

        assertThat(result.status()).isEqualTo(DocumentStatus.FAILED.name());
        assertThat(result.chunkCount()).isZero();
        verify(mapper).deleteChunksByDocumentId(7L);
        verify(mapper).updateDocument(any(KbDocument.class));
        verify(bm25).rebuild(List.of());
    }

    @Test
    void rejectsNullUpload() {
        assertThatThrownBy(() -> service.upload("alice", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("不能为空");
    }
}
