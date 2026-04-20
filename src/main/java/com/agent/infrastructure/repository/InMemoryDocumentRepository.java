package com.agent.infrastructure.repository;

import com.agent.domain.model.knowledge.Document;
import com.agent.domain.repository.DocumentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存文档仓储实现
 */
@Slf4j
@Repository
public class InMemoryDocumentRepository implements DocumentRepository {

    private final Map<String, Document> documentStore = new ConcurrentHashMap<>();

    @Override
    public String save(Document document) {
        if (document.getId() == null) {
            document.setId(UUID.randomUUID().toString());
        }
        documentStore.put(document.getId(), document);
        log.info("保存文档: {}", document.getId());
        return document.getId();
    }

    @Override
    public Optional<Document> findById(String id) {
        return Optional.ofNullable(documentStore.get(id));
    }

    @Override
    public List<Document> findAll() {
        return new ArrayList<>(documentStore.values());
    }

    @Override
    public void delete(String id) {
        documentStore.remove(id);
        log.info("删除文档: {}", id);
    }

    @Override
    public void updateStatus(String id, Document.DocumentStatus status) {
        Document document = documentStore.get(id);
        if (document != null) {
            document.setStatus(status);
            log.info("更新文档状态: {} -> {}", id, status);
        }
    }
}
