package com.agent.infrastructure.repository;

import com.agent.domain.model.agent.ModelConfig;
import com.agent.domain.repository.ModelConfigRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存模型配置仓储实现
 */
public class InMemoryModelConfigRepository implements ModelConfigRepository {

    private final Map<String, ModelConfig> store = new ConcurrentHashMap<>();

    @Override
    public void save(ModelConfig config) {
        store.put(config.name(), config);
    }

    @Override
    public Optional<ModelConfig> findByName(String name) {
        return Optional.ofNullable(store.get(name));
    }

    @Override
    public void deleteByName(String name) {
        store.remove(name);
    }
}
