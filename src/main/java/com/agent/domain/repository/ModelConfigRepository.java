package com.agent.domain.repository;

import com.agent.domain.model.agent.ModelConfig;

import java.util.Optional;

/**
 * 模型配置仓储接口
 */
public interface ModelConfigRepository {

    void save(ModelConfig config);

    Optional<ModelConfig> findByName(String name);

    void deleteByName(String name);
}
