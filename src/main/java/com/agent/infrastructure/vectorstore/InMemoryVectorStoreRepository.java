package com.agent.infrastructure.vectorstore;

import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.domain.model.knowledge.SearchQuery;
import com.agent.domain.repository.VectorStoreRepository;
import com.agent.domain.service.EmbeddingDomainService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 内存向量存储实现（用于开发测试）
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vector.store.type", havingValue = "memory")
public class InMemoryVectorStoreRepository implements VectorStoreRepository {

    private final Map<String, DocumentChunk> chunkStore = new ConcurrentHashMap<>();
    private final EmbeddingDomainService embeddingService;

    @Override
    public void saveChunks(List<DocumentChunk> chunks) {
        log.info("保存 {} 个分块到内存", chunks.size());
        chunks.forEach(chunk -> chunkStore.put(chunk.getId(), chunk));
    }

    @Override
    public List<DocumentChunk> search(SearchQuery query) {
        log.info("内存检索，查询: {}, topK: {}", query.getQuery(), query.getTopK());

        // 1. 生成查询向量
        float[] queryVector = embeddingService.generateEmbedding(query.getQuery());

        // 2. 计算所有分块的相似度
        List<DocumentChunk> results = chunkStore.values().stream()
                .peek(chunk -> {
                    double similarity = embeddingService.cosineSimilarity(queryVector, chunk.getEmbedding());
                    chunk.setRelevanceScore(similarity);
                })
                .filter(chunk -> chunk.getRelevanceScore() >= query.getSimilarityThreshold())
                .sorted(Comparator.comparingDouble(DocumentChunk::getRelevanceScore).reversed())
                .limit(query.getTopK())
                .collect(Collectors.toList());

        log.info("检索完成，返回 {} 个结果", results.size());
        return results;
    }

    @Override
    public void deleteByDocumentId(String documentId) {
        log.info("删除文档的所有分块: {}", documentId);
        chunkStore.entrySet().removeIf(entry ->
            entry.getValue().getDocumentId().equals(documentId)
        );
    }

    @Override
    public long count() {
        return chunkStore.size();
    }
}
