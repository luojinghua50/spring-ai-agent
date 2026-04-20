package com.agent.domain.service;

import com.agent.domain.model.knowledge.Document;
import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.domain.model.knowledge.SearchQuery;
import com.agent.domain.repository.DocumentRepository;
import com.agent.domain.repository.VectorStoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 知识库领域服务
 *
 * 核心职责：
 * 1. 文档导入流程编排
 * 2. 检索流程编排
 * 3. 知识库管理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseDomainService {

    private final DocumentRepository documentRepository;
    private final VectorStoreRepository vectorStoreRepository;
    private final TextChunkingDomainService chunkingService;
    private final EmbeddingDomainService embeddingService;
    private final HybridSearchService hybridSearchService;
    private final RerankService rerankService;

    /**
     * 导入文档到知识库
     */
    public String importDocument(Document document) {
        log.info("开始导入文档: {}", document.getTitle());

        try {
            // 1. 保存文档元数据
            document.setStatus(Document.DocumentStatus.PROCESSING);
            String documentId = documentRepository.save(document);
            document.setId(documentId);

            // 2. 文本分块
            List<DocumentChunk> chunks = chunkingService.chunkIntelligently(document);
            log.info("文档分块完成，共 {} 个分块", chunks.size());

            // 3. 生成向量
            embeddingService.generateEmbeddingsForChunks(chunks);
            log.info("向量生成完成");

            // 4. 存储到向量数据库
            vectorStoreRepository.saveChunks(chunks);
            log.info("向量存储完成");

            // 5. 更新文档状态
            documentRepository.updateStatus(documentId, Document.DocumentStatus.COMPLETED);

            log.info("文档导入成功: {}", documentId);
            return documentId;

        } catch (Exception e) {
            log.error("文档导入失败: {}", document.getTitle(), e);
            documentRepository.updateStatus(document.getId(), Document.DocumentStatus.FAILED);
            throw new RuntimeException("文档导入失败", e);
        }
    }

    /**
     * 语义检索（支持混合检索和重排序）
     */
    public List<DocumentChunk> search(SearchQuery query) {
        log.info("执行语义检索，查询: {}, topK: {}, 混合检索: {}, 重排序: {}",
                query.getQuery(), query.getTopK(),
                query.isEnableHybridSearch(), query.isEnableRerank());

        List<DocumentChunk> results;

        if (query.isEnableHybridSearch()) {
            // 混合检索：向量 + 关键词
            results = performHybridSearch(query);
        } else {
            // 纯向量检索
            results = vectorStoreRepository.search(query);
        }

        // 重排序
        if (query.isEnableRerank() && !results.isEmpty()) {
            results = rerankService.rerank(query.getQuery(), results);
        }

        log.info("检索完成，返回 {} 个结果", results.size());
        return results;
    }

    /**
     * 混合检索
     */
    private List<DocumentChunk> performHybridSearch(SearchQuery query) {
        log.info("执行混合检索");

        // 1. 向量检索
        List<DocumentChunk> vectorResults = vectorStoreRepository.search(query);

        // 2. 关键词检索（从向量检索结果中进行关键词匹配）
        List<DocumentChunk> keywordResults = hybridSearchService.keywordSearch(
                query.getQuery(), vectorResults, query.getTopK());

        // 3. RRF 融合
        return hybridSearchService.fusionRRF(vectorResults, keywordResults, query.getTopK());
    }

    /**
     * 删除文档
     */
    public void deleteDocument(String documentId) {
        log.info("删除文档: {}", documentId);
        vectorStoreRepository.deleteByDocumentId(documentId);
        documentRepository.delete(documentId);
    }

    /**
     * 获取知识库统计信息
     */
    public KnowledgeBaseStats getStats() {
        long documentCount = documentRepository.findAll().size();
        long chunkCount = vectorStoreRepository.count();

        return new KnowledgeBaseStats(documentCount, chunkCount);
    }

    public record KnowledgeBaseStats(long documentCount, long chunkCount) {}
}
