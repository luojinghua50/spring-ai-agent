package com.agent.interfaces.rest;

import com.agent.application.service.KnowledgeBaseApplicationService;
import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.domain.service.KnowledgeBaseDomainService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 知识库 REST API
 */
@Slf4j
@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeBaseController {

    private final KnowledgeBaseApplicationService knowledgeBaseService;

    /**
     * 上传文档
     */
    @PostMapping("/documents/upload")
    public ResponseEntity<UploadResponse> uploadDocument(@RequestParam("file") MultipartFile file) {
        log.info("接收文档上传: {}", file.getOriginalFilename());

        String documentId = knowledgeBaseService.uploadDocument(file);

        UploadResponse response = new UploadResponse();
        response.setDocumentId(documentId);
        response.setFilename(file.getOriginalFilename());
        response.setMessage("文档上传成功");

        return ResponseEntity.ok(response);
    }

    /**
     * 语义检索
     */
    @PostMapping("/search")
    public ResponseEntity<SearchResponse> search(@RequestBody SearchRequest request) {
        log.info("接收检索请求: {}", request.getQuery());

        List<DocumentChunk> results = knowledgeBaseService.search(
                request.getQuery(),
                request.getTopK() != null ? request.getTopK() : 5
        );

        SearchResponse response = new SearchResponse();
        response.setQuery(request.getQuery());
        response.setResults(results);
        response.setTotalCount(results.size());

        return ResponseEntity.ok(response);
    }

    /**
     * 删除文档
     */
    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(@PathVariable String documentId) {
        log.info("删除文档: {}", documentId);
        knowledgeBaseService.deleteDocument(documentId);
        return ResponseEntity.ok().build();
    }

    /**
     * 获取统计信息
     */
    @GetMapping("/stats")
    public ResponseEntity<KnowledgeBaseDomainService.KnowledgeBaseStats> getStats() {
        return ResponseEntity.ok(knowledgeBaseService.getStats());
    }

    @Data
    public static class UploadResponse {
        private String documentId;
        private String filename;
        private String message;
    }

    @Data
    public static class SearchRequest {
        private String query;
        private Integer topK;
    }

    @Data
    public static class SearchResponse {
        private String query;
        private List<DocumentChunk> results;
        private int totalCount;
    }
}
