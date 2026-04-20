package com.agent.application.service;

import com.agent.domain.model.agent.ModelConfig;
import com.agent.domain.repository.ModelConfigRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 配置应用服务
 * 管理模型配置
 */
@Slf4j
@Service
public class ConfigApplicationService {

    private final ModelConfigRepository modelConfigRepository;

    public ConfigApplicationService(ModelConfigRepository modelConfigRepository) {
        this.modelConfigRepository = modelConfigRepository;
    }

    public void updateApiKey(String modelName, String apiKey) {
        ModelConfig config = modelConfigRepository.findByName(modelName)
            .orElse(new ModelConfig(modelName, null, null, null));

        ModelConfig updated = new ModelConfig(
            modelName,
            apiKey,
            config.baseUrl(),
            config.model()
        );

        modelConfigRepository.save(updated);
        log.info("更新模型 {} 的API Key", modelName);
    }

    public void updateBaseUrl(String modelName, String baseUrl) {
        ModelConfig config = modelConfigRepository.findByName(modelName)
            .orElse(new ModelConfig(modelName, null, null, null));

        ModelConfig updated = new ModelConfig(
            modelName,
            config.apiKey(),
            baseUrl,
            config.model()
        );

        modelConfigRepository.save(updated);
        log.info("更新模型 {} 的Base URL", modelName);
    }

    public void updateModel(String modelName, String model) {
        ModelConfig config = modelConfigRepository.findByName(modelName)
            .orElse(new ModelConfig(modelName, null, null, null));

        ModelConfig updated = new ModelConfig(
            modelName,
            config.apiKey(),
            config.baseUrl(),
            model
        );

        modelConfigRepository.save(updated);
        log.info("更新模型 {} 的Model", modelName);
    }

    public ModelConfig getConfig(String modelName) {
        return modelConfigRepository.findByName(modelName).orElse(null);
    }
}
