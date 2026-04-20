package com.agent.application.service;

import com.agent.domain.model.knowledge.Document;
import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.domain.model.knowledge.SearchQuery;
import com.agent.domain.service.KnowledgeBaseDomainService;
import com.agent.infrastructure.parser.DocumentParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 知识库应用服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseApplicationService {

    private final KnowledgeBaseDomainService knowledgeBaseDomainService;
    private final List<DocumentParser> documentParsers;

    /**
     * 上传并导入文档（同步）
     */
    public String uploadDocument(MultipartFile file) {
        String filename = file.getOriginalFilename();
        log.info("接收文档上传请求: {}", filename);

        try {
            // 1. 选择合适的解析器
            DocumentParser parser = documentParsers.stream()
                    .filter(p -> p.supports(filename))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("不支持的文件类型: " + filename));

            // 2. 解析文档
            InputStream inputStream = file.getInputStream();
            Document document = parser.parse(inputStream, filename);

            // 3. 导入知识库
            return knowledgeBaseDomainService.importDocument(document);

        } catch (Exception e) {
            log.error("文档上传失败: {}", filename, e);
            throw new RuntimeException("文档上传失败", e);
        }
    }

    /**
     * 上传并导入文档（异步）
     */
    @Async("documentImportExecutor")
    public CompletableFuture<String> uploadDocumentAsync(MultipartFile file) {
        log.info("异步处理文档上传: {}", file.getOriginalFilename());

        try {
            String documentId = uploadDocument(file);
            return CompletableFuture.completedFuture(documentId);
        } catch (Exception e) {
            log.error("异步文档上传失败", e);
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * 批量上传文档（异步）
     */
    @Async("documentImportExecutor")
    public CompletableFuture<List<String>> uploadDocumentsBatch(List<MultipartFile> files) {
        log.info("批量异步处理文档上传，数量: {}", files.size());

        try {
            List<String> documentIds = files.stream()
                    .map(this::uploadDocument)
                    .toList();

            return CompletableFuture.completedFuture(documentIds);
        } catch (Exception e) {
            log.error("批量文档上传失败", e);
            return CompletableFuture.failedFuture(e);
        }
    }

    /**
     * 语义检索
     */
    public List<DocumentChunk> search(String query, int topK) {
        SearchQuery searchQuery = new SearchQuery();
        searchQuery.setQuery(query);
        searchQuery.setTopK(topK);
        searchQuery.setSimilarityThreshold(0.7);

        return knowledgeBaseDomainService.search(searchQuery);
    }

    /**
     * 删除文档
     */
    public void deleteDocument(String documentId) {
        knowledgeBaseDomainService.deleteDocument(documentId);
    }

    /**
     * 获取统计信息
     */
    public KnowledgeBaseDomainService.KnowledgeBaseStats getStats() {
        return knowledgeBaseDomainService.getStats();
    }
}
