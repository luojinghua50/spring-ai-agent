package com.agent.domain.model.agent;

/**
 * 模型配置值对象
 */
public record ModelConfig(String name, String apiKey, String baseUrl, String model) {

    public ModelConfig {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Model name cannot be null or empty");
        }
    }
}
