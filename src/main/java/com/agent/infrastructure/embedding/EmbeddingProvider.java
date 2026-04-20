package com.agent.infrastructure.embedding;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Embedding 模型提供者接口
 */
public interface EmbeddingProvider {
    /**
     * 生成单个文本的向量
     */
    float[] embed(String text);

    /**
     * 批量生成向量
     */
    float[][] embedBatch(String[] texts);

    /**
     * 获取向量维度
     */
    int getDimension();

    /**
     * 获取提供者名称
     */
    String getProviderName();
}
