package com.agent.infrastructure.cache;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Embedding 缓存
 *
 * 使用 LRU 缓存常见查询的 Embedding，减少重复计算
 */
@Slf4j
@Component
public class EmbeddingCache {

    private final Map<String, float[]> cache;
    private final int maxSize;

    public EmbeddingCache() {
        this.maxSize = 1000; // 默认缓存 1000 个
        this.cache = new LinkedHashMap<String, float[]>(maxSize, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, float[]> eldest) {
                return size() > maxSize;
            }
        };
    }

    /**
     * 获取缓存的 Embedding
     */
    public float[] get(String text) {
        float[] embedding = cache.get(text);
        if (embedding != null) {
            log.debug("Embedding 缓存命中: {}", text.substring(0, Math.min(50, text.length())));
        }
        return embedding;
    }

    /**
     * 缓存 Embedding
     */
    public void put(String text, float[] embedding) {
        cache.put(text, Arrays.copyOf(embedding, embedding.length));
        log.debug("缓存 Embedding: {}", text.substring(0, Math.min(50, text.length())));
    }

    /**
     * 清空缓存
     */
    public void clear() {
        cache.clear();
        log.info("Embedding 缓存已清空");
    }

    /**
     * 获取缓存统计
     */
    public CacheStats getStats() {
        return new CacheStats(cache.size(), maxSize);
    }

    public record CacheStats(int size, int maxSize) {}
}
