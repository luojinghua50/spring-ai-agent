package com.agent.domain.service;

import com.agent.domain.model.knowledge.DocumentChunk;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 重排序服务
 *
 * 使用 Cross-Encoder 模型对检索结果进行重排序，提升准确性
 */
@Slf4j
@Service
public class RerankService {

    @Value("${rerank.enabled:false}")
    private boolean enabled;

    @Value("${rerank.service.url:http://localhost:8001}")
    private String serviceUrl;

    @Value("${rerank.top.k:10}")
    private int rerankTopK;

    private final RestTemplate restTemplate = new RestTemplate();

    /**
     * 对检索结果进行重排序
     */
    public List<DocumentChunk> rerank(String query, List<DocumentChunk> chunks) {
        if (!enabled || chunks.isEmpty()) {
            log.debug("重排序未启用或结果为空，跳过");
            return chunks;
        }

        log.info("开始重排序，查询: {}, 候选数: {}", query, chunks.size());
        long startTime = System.currentTimeMillis();

        try {
            // 只对前 N 个结果进行重排序（节省计算）
            int candidateSize = Math.min(chunks.size(), rerankTopK * 2);
            List<DocumentChunk> candidates = chunks.subList(0, candidateSize);

            // 调用重排序服务
            List<RerankScore> scores = callRerankService(query, candidates);

            // 按重排序分数排序
            List<DocumentChunk> reranked = scores.stream()
                    .sorted(Comparator.comparingDouble(RerankScore::score).reversed())
                    .limit(rerankTopK)
                    .map(s -> {
                        DocumentChunk chunk = candidates.get(s.index);
                        chunk.setRelevanceScore(s.score);
                        return chunk;
                    })
                    .collect(Collectors.toList());

            long duration = System.currentTimeMillis() - startTime;
            log.info("重排序完成，返回 {} 个结果，耗时: {}ms", reranked.size(), duration);

            return reranked;

        } catch (Exception e) {
            log.error("重排序失败，返回原始结果", e);
            return chunks;
        }
    }

    /**
     * 调用重排序服务（HTTP API）
     */
    private List<RerankScore> callRerankService(String query, List<DocumentChunk> chunks) {
        try {
            // 构建请求
            Map<String, Object> request = new HashMap<>();
            request.put("query", query);
            request.put("documents", chunks.stream()
                    .map(DocumentChunk::getContent)
                    .collect(Collectors.toList()));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            // 发送请求
            String url = serviceUrl + "/rerank";
            ResponseEntity<RerankResponse> response = restTemplate.postForEntity(
                    url, entity, RerankResponse.class);

            if (response.getBody() != null && response.getBody().scores != null) {
                List<RerankScore> scores = new ArrayList<>();
                for (int i = 0; i < response.getBody().scores.size(); i++) {
                    scores.add(new RerankScore(i, response.getBody().scores.get(i)));
                }
                return scores;
            }

        } catch (Exception e) {
            log.warn("调用重排序服务失败，使用本地简化版: {}", e.getMessage());
        }

        // 降级：使用简化版重排序（基于文本匹配）
        return localRerank(query, chunks);
    }

    /**
     * 本地简化版重排序（降级方案）
     */
    private List<RerankScore> localRerank(String query, List<DocumentChunk> chunks) {
        List<RerankScore> scores = new ArrayList<>();
        String queryLower = query.toLowerCase();

        for (int i = 0; i < chunks.size(); i++) {
            String content = chunks.get(i).getContent().toLowerCase();

            // 简单的文本匹配分数
            double score = 0.0;

            // 完全匹配
            if (content.contains(queryLower)) {
                score += 1.0;
            }

            // 词语匹配
            String[] queryWords = queryLower.split("\\s+");
            for (String word : queryWords) {
                if (content.contains(word)) {
                    score += 0.5;
                }
            }

            scores.add(new RerankScore(i, score));
        }

        return scores;
    }

    private record RerankScore(int index, double score) {}

    private static class RerankResponse {
        public List<Double> scores;
    }
}
