package com.agent.infrastructure.embedding;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Embedding 提供者测试
 */
@Slf4j
@SpringBootTest
public class EmbeddingProviderTest {

    @Autowired
    private EmbeddingProviderFactory providerFactory;

    @Test
    public void testLocalEmbedding() {
        // 获取本地 ONNX 提供者
        EmbeddingProvider provider = providerFactory.getProvider("onnx");

        // 测试单个文本
        String text = "这是一个测试文本";
        float[] embedding = provider.embed(text);

        log.info("提供者: {}", provider.getProviderName());
        log.info("向量维度: {}", embedding.length);
        log.info("向量前5个值: [{}, {}, {}, {}, {}]",
            embedding[0], embedding[1], embedding[2], embedding[3], embedding[4]);

        assertThat(embedding).isNotNull();
        assertThat(embedding.length).isEqualTo(provider.getDimension());
    }

    @Test
    public void testBatchEmbedding() {
        EmbeddingProvider provider = providerFactory.getProvider();

        String[] texts = {
            "人工智能是计算机科学的一个分支",
            "机器学习是人工智能的核心技术",
            "深度学习是机器学习的一个子领域"
        };

        long startTime = System.currentTimeMillis();
        float[][] embeddings = provider.embedBatch(texts);
        long elapsed = System.currentTimeMillis() - startTime;

        log.info("批量生成 {} 个向量，耗时: {}ms", texts.length, elapsed);

//        assertThat(embeddings).hasSize(texts.length);
        for (float[] embedding : embeddings) {
            assertThat(embedding.length).isEqualTo(provider.getDimension());
        }
    }

    @Test
    public void testSimilarity() {
        EmbeddingProvider provider = providerFactory.getProvider();

        String text1 = "人工智能技术";
        String text2 = "AI技术";
        String text3 = "天气很好";

        float[] emb1 = provider.embed(text1);
        float[] emb2 = provider.embed(text2);
        float[] emb3 = provider.embed(text3);

        double sim12 = cosineSimilarity(emb1, emb2);
        double sim13 = cosineSimilarity(emb1, emb3);

        log.info("'{}' 和 '{}' 的相似度: {}", text1, text2, sim12);
        log.info("'{}' 和 '{}' 的相似度: {}", text1, text3, sim13);

        // 语义相近的文本相似度应该更高
        assertThat(sim12).isGreaterThan(sim13);
    }

    @Test
    public void testPerformance() {
        EmbeddingProvider provider = providerFactory.getProvider();

        String text = "这是一个性能测试文本，用于测试 Embedding 生成的速度。";

        // 预热
        for (int i = 0; i < 10; i++) {
            provider.embed(text);
        }

        // 测试
        int iterations = 100;
        long startTime = System.currentTimeMillis();

        for (int i = 0; i < iterations; i++) {
            provider.embed(text);
        }

        long elapsed = System.currentTimeMillis() - startTime;
        double avgTime = (double) elapsed / iterations;

        log.info("生成 {} 次 Embedding，总耗时: {}ms，平均: {:.2f}ms",
            iterations, elapsed, avgTime);
    }

    private double cosineSimilarity(float[] a, float[] b) {
        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
