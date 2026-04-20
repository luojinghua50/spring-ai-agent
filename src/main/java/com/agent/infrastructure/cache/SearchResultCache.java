package com.agent.infrastructure.cache;

import com.agent.domain.model.knowledge.DocumentChunk;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 检索结果缓存
 *
 * 使用 LRU 缓存热门检索结果，提升响应速度
 */
@Slf4j
@Component
public class SearchResultCache {

    private final Map<String, CachedResult> cache;
    private final int maxSize;
    private final long ttlMillis;

    public SearchResultCache() {
        this.maxSize = 500; // 默认缓存 500 个查询
        this.ttlMillis = 5 * 60 * 1000; // 5 分钟过期
        this.cache = new LinkedHashMap<String, CachedResult>(maxSize, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, CachedResult> eldest) {
                return size() > maxSize;
            }
        };
    }

    /**
     * 获取缓存的检索结果
     */
    public List<DocumentChunk> get(String query, int topK) {
        String key = buildKey(query, topK);
        CachedResult result = cache.get(key);

        if (result == null) {
            return null;
        }

        // 检查是否过期
        if (System.currentTimeMillis() - result.timestamp > ttlMillis) {
            cache.remove(key);
            log.debug("检索结果缓存已过期: {}", query);
            return null;
        }

        log.debug("检索结果缓存命中: {}", query);
        return result.results;
    }

    /**
     * 缓存检索结果
     */
    public void put(String query, int topK, List<DocumentChunk> results) {
        String key = buildKey(query, topK);
        cache.put(key, new CachedResult(results, System.currentTimeMillis()));
        log.debug("缓存检索结果: {}", query);
    }

    /**
     * 清空缓存
     */
    public void clear() {
        cache.clear();
        log.info("检索结果缓存已清空");
    }

    /**
     * 获取缓存统计
     */
    public CacheStats getStats() {
        return new CacheStats(cache.size(), maxSize);
    }

    private String buildKey(String query, int topK) {
        return query + ":" + topK;
    }

    private record CachedResult(List<DocumentChunk> results, long timestamp) {}

    public record CacheStats(int size, int maxSize) {}
}
