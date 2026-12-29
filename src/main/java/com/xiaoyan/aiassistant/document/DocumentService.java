package com.xiaoyan.aiassistant.document;

import com.xiaoyan.aiassistant.retrieval.Bm25Service;
import com.xiaoyan.aiassistant.retrieval.VectorNamespace;
import com.xiaoyan.aiassistant.retrieval.VectorStoreService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// 文档入库、列表和删除的业务服务。
@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {
    private static final List<String> SUPPORTED_EXTENSIONS =
            List.of(".pdf", ".doc", ".docx", ".md", ".txt", ".ppt", ".pptx", ".xls", ".xlsx");

    private final DocumentMapper documentMapper;
    private final DocumentTextExtractor extractor;
    private final TextCleaner cleaner;
    private final DocumentChunkingService chunkingService;
    private final VectorStoreService vectorStoreService;
    private final Bm25Service bm25Service;

    // 解析上传文件并写入知识库索引。
    public DocumentUploadResponse upload(String userId, MultipartFile file) throws IOException {
        validateFile(file);
        LocalDateTime now = LocalDateTime.now();
        KbDocument document = new KbDocument(
                null,
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize(),
                DocumentStatus.PROCESSING.name(),
                0,
                null,
                now,
                now
        );
        document.setUserId(userId);
        documentMapper.insertDocument(document);
        List<String> vectorIds = new java.util.ArrayList<>();
        try {
            String text = cleaner.clean(extractor.extract(file));
            if (!StringUtils.hasText(text)) {
                throw new IllegalArgumentException("文件中未提取到可用文本");
            }
            List<DocumentChunk> chunks = chunkingService.split(text);
            if (chunks.isEmpty()) {
                throw new IllegalArgumentException("文档未生成有效知识片段");
            }
            for (DocumentChunk chunk : chunks) {
                KbChunk kbChunk = toKbChunk(document, chunk);
                documentMapper.insertChunk(kbChunk);
                vectorIds.add(kbChunk.getVectorId());
                vectorStoreService.add(VectorNamespace.KNOWLEDGE, kbChunk.getVectorId(), kbChunk.getContent(), metadata(document, kbChunk));
            }
            document.setStatus(DocumentStatus.READY.name());
            document.setChunkCount(chunks.size());
            document.setErrorMessage(null);
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateDocument(document);
            bm25Service.rebuild(documentMapper.findReadyChunks());
            return new DocumentUploadResponse(document.getId(), document.getFileName(), document.getStatus(), chunks.size());
        } catch (RuntimeException | IOException ex) {
            vectorStoreService.remove(VectorNamespace.KNOWLEDGE, vectorIds);
            documentMapper.deleteChunksByDocumentId(document.getId());
            document.setStatus(DocumentStatus.FAILED.name());
            document.setChunkCount(0);
            document.setErrorMessage(errorMessage(ex));
            document.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateDocument(document);
            bm25Service.rebuild(documentMapper.findReadyChunks());
            log.warn("Document ingestion failed for document {}: {}", document.getId(), ex.getMessage());
            return new DocumentUploadResponse(document.getId(), document.getFileName(), document.getStatus(), 0);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
        String fileName = file.getOriginalFilename();
        if (!StringUtils.hasText(fileName)) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        String normalized = fileName.toLowerCase(java.util.Locale.ROOT);
        if (SUPPORTED_EXTENSIONS.stream().noneMatch(normalized::endsWith)) {
            throw new IllegalArgumentException("不支持的文件格式，请上传 PDF、Word、Markdown、TXT、PPT 或 Excel 文件");
        }
    }

    private String errorMessage(Exception ex) {
        String message = StringUtils.hasText(ex.getMessage()) ? ex.getMessage() : "文档解析或索引失败";
        return message.length() > 500 ? message.substring(0, 500) : message;
    }

    // 查询当前用户的文档元数据列表。
    public List<KbDocument> list(String userId) {
        return documentMapper.findDocumentsByUserId(userId);
    }

    // 删除文档及其 chunk、向量和 BM25 索引。
    public void delete(String userId, Long documentId) {
        KbDocument document = documentMapper.findDocumentByUserId(documentId, userId);
        if (document == null) {
            throw new IllegalArgumentException("文档不存在或无权删除");
        }
        List<KbChunk> chunks = documentMapper.findChunksByDocumentId(documentId);
        vectorStoreService.remove(VectorNamespace.KNOWLEDGE, chunks.stream().map(KbChunk::getVectorId).toList());
        documentMapper.deleteChunksByDocumentId(documentId);
        documentMapper.deleteDocumentByUserId(documentId, userId);
        bm25Service.rebuild(documentMapper.findReadyChunks());
    }

    // 批量恢复知识库向量索引。
    public int reindexKnowledgeVectors() {
        List<KbChunk> chunks = documentMapper.findReadyChunks();
        vectorStoreService.reindexKnowledge(chunks);
        return chunks.size();
    }

    // 插入新文档时将归属用户一并带入，便于 MySQL 与向量库双重隔离。
    private KbChunk toKbChunk(KbDocument document, DocumentChunk chunk) {
        return new KbChunk(
                null,
                document.getId(),
                document.getUserId(),
                "doc-" + document.getId() + "-chunk-" + chunk.index() + "-" + UUID.randomUUID(),
                chunk.index(),
                chunk.title(),
                chunk.sectionPath(),
                chunk.content(),
                chunk.tokenEstimate(),
                LocalDateTime.now()
        );
    }

    // 构造写入向量库的元数据，数字统一转字符串以兼容 Pinecone。
    private Map<String, String> metadata(KbDocument document, KbChunk chunk) {
        Map<String, String> metadata = new HashMap<>();
        metadata.put("userId", document.getUserId());
        metadata.put("documentId", String.valueOf(document.getId()));
        metadata.put("chunkId", String.valueOf(chunk.getId()));
        metadata.put("title", nullToEmpty(chunk.getTitle()));
        metadata.put("source", nullToEmpty(document.getFileName()));
        metadata.put("chunkIndex", String.valueOf(chunk.getChunkIndex()));
        return metadata;
    }

    // 将空值转为空字符串。
    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
