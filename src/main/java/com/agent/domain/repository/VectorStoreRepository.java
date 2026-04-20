package com.agent.domain.repository;

import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.domain.model.knowledge.SearchQuery;
import java.util.List;

/**
 * 向量存储仓储接口
 */
public interface VectorStoreRepository {
    void saveChunks(List<DocumentChunk> chunks);
    List<DocumentChunk> search(SearchQuery query);
    void deleteByDocumentId(String documentId);
    long count();
}
