package com.agent.domain.service;

import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.infrastructure.cache.EmbeddingCache;
import com.agent.infrastructure.embedding.EmbeddingProvider;
import com.agent.infrastructure.embedding.EmbeddingProviderFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 向量化领域服务
 *
 * 支持多种 Embedding 模型：
 * 1. OpenAI text-embedding-3-small/large
 * 2. 本地模型（如 BGE, M3E）- 通过 ONNX Runtime
 * 3. 通义千问 Embedding
 * 4. Python 服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingDomainService {

    private final EmbeddingProviderFactory providerFactory;
    private final EmbeddingCache embeddingCache;

    @Value("${embedding.cache.enabled:true}")
    private boolean cacheEnabled;

    /**
     * 为文本生成向量（带缓存）
     */
    public float[] generateEmbedding(String text) {
        // 尝试从缓存获取
        if (cacheEnabled) {
            float[] cached = embeddingCache.get(text);
            if (cached != null) {
                return cached;
            }
        }

        // 生成向量
        EmbeddingProvider provider = providerFactory.getProvider();
        log.debug("使用 {} 生成文本向量，文本长度: {}", provider.getProviderName(), text.length());
        float[] embedding = provider.embed(text);

        // 缓存结果
        if (cacheEnabled) {
            embeddingCache.put(text, embedding);
        }

        return embedding;
    }

    /**
     * 批量生成向量
     */
    public void generateEmbeddingsForChunks(List<DocumentChunk> chunks) {
        log.info("开始为 {} 个分块生成向量", chunks.size());

        try {
            EmbeddingProvider provider = providerFactory.getProvider();
            log.debug("使用 {} 批量生成向量", provider.getProviderName());

            // 提取所有文本内容
            String[] texts = chunks.stream()
                    .map(DocumentChunk::getContent)
                    .toArray(String[]::new);

            // 批量调用 API
            float[][] embeddings = provider.embedBatch(texts);

            // 将向量设置回对应的分块
            for (int i = 0; i < chunks.size(); i++) {
                chunks.get(i).setEmbedding(embeddings[i]);

                // 缓存每个向量
                if (cacheEnabled) {
                    embeddingCache.put(texts[i], embeddings[i]);
                }
            }

            log.info("向量生成完成");
        } catch (Exception e) {
            log.error("批量生成向量失败", e);
            throw new RuntimeException("向量生成失败", e);
        }
    }

    /**
     * 计算余弦相似度
     */
    public double cosineSimilarity(float[] vec1, float[] vec2) {
        if (vec1.length != vec2.length) {
            throw new IllegalArgumentException("向量维度不匹配");
        }

        double dotProduct = 0.0;
        double norm1 = 0.0;
        double norm2 = 0.0;

        for (int i = 0; i < vec1.length; i++) {
            dotProduct += vec1[i] * vec2[i];
            norm1 += vec1[i] * vec1[i];
            norm2 += vec2[i] * vec2[i];
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
