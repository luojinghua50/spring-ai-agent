package com.agent.infrastructure.embedding;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;


import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * HTTP Embedding Provider
 *
 * 调用 Python embedding-service 的 HTTP API
 * POST /embeddings
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "embedding.provider", havingValue = "http")
public class OnnxEmbeddingProvider implements EmbeddingProvider {

    @Value("${embedding.http.url:http://localhost:8000}")
    private String serviceUrl;

    @Value("${embedding.http.dimension:1024}")
    private int dimension;

    @Value("${embedding.http.timeout:30000}")
    private int timeout;

    private RestTemplate restTemplate;
    private ObjectMapper objectMapper;

    @PostConstruct
    public void init() {
        log.info("初始化 HTTP Embedding Provider: {}", serviceUrl);
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();

        // 测试连接
        try {
            String healthUrl = serviceUrl + "/health";
            ResponseEntity<String> response = restTemplate.getForEntity(healthUrl, String.class);
            log.info("Embedding 服务健康检查成功: {}", response.getBody());
        } catch (Exception e) {
            log.warn("Embedding 服务连接失败，请确保服务已启动: {}", serviceUrl);
        }
    }

    @Override
    public float[] embed(String text) {
        try {
            // 调用批量接口
            float[][] embeddings = embedBatch(new String[]{text});
            return embeddings[0];

        } catch (Exception e) {
            log.error("生成 Embedding 失败", e);
            throw new RuntimeException("Embedding 生成失败", e);
        }
    }

    @Override
    public float[][] embedBatch(String[] texts) {
        log.debug("批量生成 Embedding，数量: {}", texts.length);
        long startTime = System.currentTimeMillis();

        try {
            // 构建请求
            EmbeddingRequest request = new EmbeddingRequest();
            request.setTexts(Arrays.asList(texts));
            request.setNormalize(true);

            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<EmbeddingRequest> entity = new HttpEntity<>(request, headers);

            // 发送请求
            String url = serviceUrl + "/embeddings";
            ResponseEntity<EmbeddingResponse> response = restTemplate.postForEntity(
                    url,
                    entity,
                    EmbeddingResponse.class
            );

            if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
                throw new RuntimeException("HTTP 请求失败: " + response.getStatusCode());
            }

            EmbeddingResponse responseBody = response.getBody();

            // 转换为 float[][]
            float[][] embeddings = new float[responseBody.getEmbeddings().size()][];
            for (int i = 0; i < responseBody.getEmbeddings().size(); i++) {
                List<Double> embedding = responseBody.getEmbeddings().get(i);
                embeddings[i] = new float[embedding.size()];
                for (int j = 0; j < embedding.size(); j++) {
                    embeddings[i][j] = embedding.get(j).floatValue();
                }
            }

            long duration = System.currentTimeMillis() - startTime;
            log.info("批量生成 {} 个 Embedding 完成，耗时: {}ms (服务端: {}ms)",
                    texts.length, duration, responseBody.getElapsedMs());

            return embeddings;

        } catch (Exception e) {
            log.error("批量生成 Embedding 失败", e);
            throw new RuntimeException("批量 Embedding 生成失败", e);
        }
    }

    @Override
    public int getDimension() {
        return dimension;
    }

    @Override
    public String getProviderName() {
        return "HTTP-Embedding-Service";
    }

    /**
     * Embedding 请求
     */
    @Data
    private static class EmbeddingRequest {
        private List<String> texts;
        private boolean normalize = true;
    }

    /**
     * Embedding 响应
     */
    @Data
    private static class EmbeddingResponse {
        private List<List<Double>> embeddings;
        private int dimension;
        private int count;

        @JsonProperty("elapsed_ms")
        private double elapsedMs;
    }
}
