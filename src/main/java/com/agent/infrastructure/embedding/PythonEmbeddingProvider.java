package com.agent.infrastructure.embedding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Python Embedding 服务客户端
 *
 * 需要先启动 Python 服务：
 * python embedding_service.py
 *
 * 优点：
 * - 模型丰富，易于切换
 * - 开发快速
 * - 支持 GPU 加速
 *
 * 缺点：
 * - 需要额外的 Python 服务
 * - 网络开销
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PythonEmbeddingProvider implements EmbeddingProvider {

    private final RestTemplate restTemplate;

    @Value("${embedding.python.service-url:http://localhost:5000}")
    private String serviceUrl;

    @Value("${embedding.python.dimension:512}")
    private int dimension;

    @Override
    public float[] embed(String text) {
        return embedBatch(new String[]{text})[0];
    }

    @Override
    public float[][] embedBatch(String[] texts) {
        try {
            String url = serviceUrl + "/embed";

            // 构建请求
            Map<String, Object> request = new HashMap<>();
            request.put("texts", texts);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);

            // 调用 Python 服务
            ResponseEntity<EmbeddingResponse> response = restTemplate.postForEntity(
                url,
                entity,
                EmbeddingResponse.class
            );

            if (response.getBody() == null || response.getBody().getEmbeddings() == null) {
                throw new RuntimeException("Python 服务返回空结果");
            }

            List<List<Float>> embeddings = response.getBody().getEmbeddings();

            // 转换为 float[][]
            float[][] result = new float[embeddings.size()][];
            for (int i = 0; i < embeddings.size(); i++) {
                List<Float> embedding = embeddings.get(i);
                result[i] = new float[embedding.size()];
                for (int j = 0; j < embedding.size(); j++) {
                    result[i][j] = embedding.get(j);
                }
            }

            return result;

        } catch (Exception e) {
            log.error("调用 Python Embedding 服务失败", e);
            throw new RuntimeException("Embedding 生成失败", e);
        }
    }

    @Override
    public int getDimension() {
        return dimension;
    }

    @Override
    public String getProviderName() {
        return "Python-Service";
    }

    /**
     * Python 服务响应
     */
    private static class EmbeddingResponse {
        private List<List<Float>> embeddings;

        public List<List<Float>> getEmbeddings() {
            return embeddings;
        }

        public void setEmbeddings(List<List<Float>> embeddings) {
            this.embeddings = embeddings;
        }
    }
}
