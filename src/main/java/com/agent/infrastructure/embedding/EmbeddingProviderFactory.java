package com.agent.infrastructure.embedding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Embedding 提供者工厂
 *
 * 根据配置选择合适的 Embedding 提供者
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmbeddingProviderFactory {

    private final OnnxEmbeddingProvider httpProvider;
    private final OpenAIEmbeddingProvider openAIProvider;
    private final PythonEmbeddingProvider pythonProvider;

    @Value("${embedding.provider:http}")
    private String providerType;

    /**
     * 获取当前配置的 Embedding 提供者
     */
    public EmbeddingProvider getProvider() {
        return switch (providerType.toLowerCase()) {
            case "http" -> {
                log.debug("使用 HTTP Embedding Service");
                yield httpProvider;
            }
            case "openai" -> {
                log.debug("使用 OpenAI Embedding");
                yield openAIProvider;
            }
            case "python" -> {
                log.debug("使用 Python 服务");
                yield pythonProvider;
            }
            default -> {
                log.warn("未知的 Embedding 提供者: {}, 使用默认 HTTP", providerType);
                yield httpProvider;
            }
        };
    }

    /**
     * 获取指定类型的提供者
     */
    public EmbeddingProvider getProvider(String type) {
        return switch (type.toLowerCase()) {
            case "http" -> httpProvider;
            case "openai" -> openAIProvider;
            case "python" -> pythonProvider;
            default -> throw new IllegalArgumentException("不支持的提供者类型: " + type);
        };
    }
}
