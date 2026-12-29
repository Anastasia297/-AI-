package com.xiaoyan.aiassistant.controller;

import com.xiaoyan.aiassistant.auth.SessionUser;
import com.xiaoyan.aiassistant.document.DocumentService;
import com.xiaoyan.aiassistant.document.DocumentUploadResponse;
import com.xiaoyan.aiassistant.document.KbDocument;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

// 文档上传、查询和删除接口。
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {
    private final DocumentService documentService;

    // 上传文档并触发解析、分块和向量入库。
    @PostMapping
    public DocumentUploadResponse upload(@RequestPart("file") MultipartFile file, HttpSession session) throws IOException {
        return documentService.upload(SessionUser.requireUsername(session), file);
    }

    // 查询已入库文档列表。
    @GetMapping
    public List<KbDocument> list(HttpSession session) {
        return documentService.list(SessionUser.requireUsername(session));
    }

    // 删除文档并同步清理 chunk、向量和 BM25 索引。
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, HttpSession session) {
        documentService.delete(SessionUser.requireUsername(session), id);
    }
}

