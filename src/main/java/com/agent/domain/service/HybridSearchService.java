package com.agent.domain.service;

import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.infrastructure.nlp.ChineseTokenizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 混合检索服务
 *
 * 结合向量检索和关键词检索，使用 RRF (Reciprocal Rank Fusion) 融合结果
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HybridSearchService {

    private final ChineseTokenizer tokenizer;

    /**
     * 关键词检索（BM25 + 中文分词）
     */
    public List<DocumentChunk> keywordSearch(String query, List<DocumentChunk> candidates, int topK) {
        log.debug("执行关键词检索，查询: {}", query);

        // 使用 HanLP 分词并过滤停用词
        Set<String> queryTerms = tokenizer.tokenizeForSearch(query);

        if (queryTerms.isEmpty()) {
            log.warn("查询分词后为空，返回空结果");
            return List.of();
        }

        log.debug("查询分词结果: {}", queryTerms);

        // 计算 BM25 分数
        Map<DocumentChunk, Double> scores = new HashMap<>();
        for (DocumentChunk chunk : candidates) {
            double score = calculateBM25Score(queryTerms, chunk.getContent());
            scores.put(chunk, score);
        }

        // 排序并返回 Top-K
        return scores.entrySet().stream()
                .sorted(Map.Entry.<DocumentChunk, Double>comparingByValue().reversed())
                .limit(topK)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * RRF (Reciprocal Rank Fusion) 融合
     *
     * 公式: RRF(d) = Σ 1/(k + rank(d))
     * k 通常取 60
     */
    public List<DocumentChunk> fusionRRF(List<DocumentChunk> vectorResults,
                                          List<DocumentChunk> keywordResults,
                                          int topK) {
        log.debug("执行 RRF 融合，向量结果: {}, 关键词结果: {}",
                vectorResults.size(), keywordResults.size());

        final int k = 60;
        Map<String, Double> rrfScores = new HashMap<>();
        Map<String, DocumentChunk> chunkMap = new HashMap<>();

        // 计算向量检索的 RRF 分数
        for (int i = 0; i < vectorResults.size(); i++) {
            DocumentChunk chunk = vectorResults.get(i);
            String id = chunk.getId();
            double score = 1.0 / (k + i + 1);
            rrfScores.merge(id, score, Double::sum);
            chunkMap.put(id, chunk);
        }

        // 计算关键词检索的 RRF 分数
        for (int i = 0; i < keywordResults.size(); i++) {
            DocumentChunk chunk = keywordResults.get(i);
            String id = chunk.getId();
            double score = 1.0 / (k + i + 1);
            rrfScores.merge(id, score, Double::sum);
            chunkMap.putIfAbsent(id, chunk);
        }

        // 按 RRF 分数排序
        List<DocumentChunk> fusedResults = rrfScores.entrySet().stream()
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .limit(topK)
                .map(entry -> {
                    DocumentChunk chunk = chunkMap.get(entry.getKey());
                    chunk.setRelevanceScore(entry.getValue());
                    return chunk;
                })
                .collect(Collectors.toList());

        log.info("RRF 融合完成，返回 {} 个结果", fusedResults.size());
        return fusedResults;
    }

    /**
     * BM25 分数计算（支持中文分词）
     */
    private double calculateBM25Score(Set<String> queryTerms, String content) {
        double score = 0.0;
        final double k1 = 1.5;
        final double b = 0.75;
        final int avgDocLength = 500; // 假设平均文档长度

        // 对文档内容分词
        List<String> contentTerms = tokenizer.tokenizeWithStopWords(content);
        int docLength = contentTerms.size();

        // 转为小写便于匹配
        List<String> contentTermsLower = contentTerms.stream()
                .map(String::toLowerCase)
                .collect(Collectors.toList());

        for (String term : queryTerms) {
            // 计算词频
            long termFreq = contentTermsLower.stream()
                    .filter(t -> t.equals(term))
                    .count();

            if (termFreq > 0) {
                double idf = Math.log(1.0 + 1.0); // 简化版 IDF
                double tf = (termFreq * (k1 + 1)) /
                        (termFreq + k1 * (1 - b + b * docLength / avgDocLength));
                score += idf * tf;
            }
        }

        return score;
    }
}
