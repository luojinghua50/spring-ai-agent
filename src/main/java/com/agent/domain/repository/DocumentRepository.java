package com.agent.domain.repository;

import com.agent.domain.model.knowledge.Document;
import java.util.List;
import java.util.Optional;

/**
 * 文档仓储接口
 */
public interface DocumentRepository {
    String save(Document document);
    Optional<Document> findById(String id);
    List<Document> findAll();
    void delete(String id);
    void updateStatus(String id, Document.DocumentStatus status);
}
