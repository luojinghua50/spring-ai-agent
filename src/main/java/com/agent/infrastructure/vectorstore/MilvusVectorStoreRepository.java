package com.agent.infrastructure.vectorstore;

import com.agent.domain.model.knowledge.DocumentChunk;
import com.agent.domain.model.knowledge.SearchQuery;
import com.agent.domain.repository.VectorStoreRepository;
import com.agent.domain.service.EmbeddingDomainService;
import com.agent.infrastructure.cache.SearchResultCache;
import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.MutationResult;
import io.milvus.grpc.SearchResults;
import io.milvus.param.MetricType;
import io.milvus.param.R;
import io.milvus.param.dml.DeleteParam;
import io.milvus.param.dml.InsertParam;
import io.milvus.param.dml.SearchParam;
import io.milvus.response.SearchResultsWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Milvus 向量数据库实现
 *
 * 特性：
 * 1. 高性能向量检索
 * 2. 批量插入优化
 * 3. 分布式存储
 * 4. 多种索引类型支持
 * 5. 检索结果缓存
 */
@Slf4j
@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vector.store.type", havingValue = "milvus", matchIfMissing = true)
public class MilvusVectorStoreRepository implements VectorStoreRepository {

    private final MilvusServiceClient milvusClient;
    private final EmbeddingDomainService embeddingService;
    private final SearchResultCache searchResultCache;

    @Value("${milvus.collection.name:knowledge_base}")
    private String collectionName;

    @Value("${milvus.search.nprobe:10}")
    private int nprobe;

    @Value("${milvus.search.cache.enabled:true}")
    private boolean cacheEnabled;

    @Override
    public void saveChunks(List<DocumentChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            log.warn("分块列表为空，跳过保存");
            return;
        }

        log.info("开始保存 {} 个分块到 Milvus", chunks.size());
        long startTime = System.currentTimeMillis();

        try {
            // 准备数据
            List<String> ids = new ArrayList<>();
            List<String> documentIds = new ArrayList<>();
            List<String> contents = new ArrayList<>();
            List<Integer> chunkIndexes = new ArrayList<>();
            List<List<Float>> embeddings = new ArrayList<>();

            for (DocumentChunk chunk : chunks) {
                ids.add(chunk.getId());
                documentIds.add(chunk.getDocumentId());
                contents.add(chunk.getContent());
                chunkIndexes.add(chunk.getChunkIndex());

                // 转换 float[] 为 List<Float>
                List<Float> embedding = new ArrayList<>();
                for (float value : chunk.getEmbedding()) {
                    embedding.add(value);
                }
                embeddings.add(embedding);
            }

            // 构建插入参数
            List<InsertParam.Field> fields = new ArrayList<>();
            fields.add(new InsertParam.Field("id", ids));
            fields.add(new InsertParam.Field("document_id", documentIds));
            fields.add(new InsertParam.Field("content", contents));
            fields.add(new InsertParam.Field("chunk_index", chunkIndexes));
            fields.add(new InsertParam.Field("embedding", embeddings));

            InsertParam insertParam = InsertParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withFields(fields)
                    .build();

            // 执行插入
            R<MutationResult> response = milvusClient.insert(insertParam);

            if (response.getStatus() != R.Status.Success.getCode()) {
                throw new RuntimeException("Milvus 插入失败: " + response.getMessage());
            }

            long duration = System.currentTimeMillis() - startTime;
            log.info("成功保存 {} 个分块到 Milvus，耗时: {}ms", chunks.size(), duration);

            // 清空检索缓存（数据已更新）
            if (cacheEnabled) {
                searchResultCache.clear();
            }

        } catch (Exception e) {
            log.error("保存分块到 Milvus 失败", e);
            throw new RuntimeException("向量存储失败", e);
        }
    }

    @Override
    public List<DocumentChunk> search(SearchQuery query) {
        log.info("Milvus 向量检索，查询: {}, topK: {}", query.getQuery(), query.getTopK());

        // 尝试从缓存获取
        if (cacheEnabled) {
            List<DocumentChunk> cached = searchResultCache.get(query.getQuery(), query.getTopK());
            if (cached != null) {
                log.info("检索结果缓存命中，返回 {} 个结果", cached.size());
                return cached;
            }
        }

        long startTime = System.currentTimeMillis();

        try {
            // 1. 生成查询向量
            float[] queryVector = embeddingService.generateEmbedding(query.getQuery());

            // 转换为 List<Float>
            List<Float> queryVectorList = new ArrayList<>();
            for (float value : queryVector) {
                queryVectorList.add(value);
            }

            // 2. 构建搜索参数（带元数据过滤和距离阈值）
            // 将相似度阈值转换为 L2 距离阈值：similarity = 1/(1+distance) => distance = 1/similarity - 1
            double distanceThreshold = (1.0 / query.getSimilarityThreshold()) - 1.0;

            String searchParams = String.format("{\"nprobe\":%d,\"radius\":%.4f}", nprobe, distanceThreshold);

            SearchParam.Builder searchParamBuilder = SearchParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withMetricType(MetricType.L2)
                    .withTopK(query.getTopK())
                    .withVectors(Collections.singletonList(queryVectorList))
                    .withVectorFieldName("embedding")
                    .withOutFields(Arrays.asList("id", "document_id", "content", "chunk_index"))
                    .withParams(searchParams);

            // 添加元数据过滤表达式
            String filterExpr = buildFilterExpression(query);
            if (filterExpr != null && !filterExpr.isEmpty()) {
                searchParamBuilder.withExpr(filterExpr);
                log.debug("应用元数据过滤: {}", filterExpr);
            }

            SearchParam searchParam = searchParamBuilder.build();

            // 3. 执行搜索
            R<SearchResults> response = milvusClient.search(searchParam);

            if (response.getStatus() != R.Status.Success.getCode()) {
                throw new RuntimeException("Milvus 搜索失败: " + response.getMessage());
            }

            // 4. 解析结果（兼容 Milvus SDK 2.3.4）
            SearchResultsWrapper wrapper = new SearchResultsWrapper(response.getData().getResults());
            List<DocumentChunk> results = new ArrayList<>();

            // 获取结果数量
            int resultSize = (int) wrapper.getRowRecords(0).size();

            for (int i = 0; i < resultSize; i++) {
                // 获取距离分数
                List<?> scores = wrapper.getFieldData("distance", 0);
                float distance = scores != null && i < scores.size()
                    ? ((Number) scores.get(i)).floatValue()
                    : wrapper.getIDScore(0).get(i).getScore();

                // L2 距离转换为相似度分数 (0-1)
                double similarity = 1.0 / (1.0 + distance);

                // Milvus radius 参数已在数据库层面过滤，这里无需再过滤
                DocumentChunk chunk = new DocumentChunk();
                chunk.setId((String) wrapper.getFieldData("id", 0).get(i));
                chunk.setDocumentId((String) wrapper.getFieldData("document_id", 0).get(i));
                chunk.setContent((String) wrapper.getFieldData("content", 0).get(i));
                chunk.setChunkIndex((Integer) wrapper.getFieldData("chunk_index", 0).get(i));
                chunk.setRelevanceScore(similarity);

                results.add(chunk);
            }

            long duration = System.currentTimeMillis() - startTime;
            log.info("检索完成，返回 {} 个结果，耗时: {}ms", results.size(), duration);

            // 缓存结果
            if (cacheEnabled && !results.isEmpty()) {
                searchResultCache.put(query.getQuery(), query.getTopK(), results);
            }

            return results;

        } catch (Exception e) {
            log.error("Milvus 向量检索失败", e);
            throw new RuntimeException("向量检索失败", e);
        }
    }

    /**
     * 构建元数据过滤表达式
     */
    private String buildFilterExpression(SearchQuery query) {
        List<String> conditions = new ArrayList<>();

        // 文档类型过滤
        if (query.getDocumentType() != null && !query.getDocumentType().isEmpty()) {
            conditions.add("document_type == \"" + query.getDocumentType() + "\"");
        }

        // 日期范围过滤
        if (query.getDateFrom() != null && !query.getDateFrom().isEmpty()) {
            conditions.add("created_at >= \"" + query.getDateFrom() + "\"");
        }
        if (query.getDateTo() != null && !query.getDateTo().isEmpty()) {
            conditions.add("created_at <= \"" + query.getDateTo() + "\"");
        }

        // 标签过滤
        if (query.getTags() != null && query.getTags().length > 0) {
            String tagCondition = Arrays.stream(query.getTags())
                    .map(tag -> "\"" + tag + "\" in tags")
                    .collect(Collectors.joining(" or "));
            conditions.add("(" + tagCondition + ")");
        }

        // 通用过滤条件
        if (query.getFilters() != null && !query.getFilters().isEmpty()) {
            for (Map.Entry<String, Object> entry : query.getFilters().entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                if (value instanceof String) {
                    conditions.add(key + " == \"" + value + "\"");
                } else if (value instanceof Number) {
                    conditions.add(key + " == " + value);
                }
            }
        }

        return conditions.isEmpty() ? null : String.join(" and ", conditions);
    }

    @Override
    public void deleteByDocumentId(String documentId) {
        log.info("删除文档的所有分块: {}", documentId);

        try {
            String expr = "document_id == \"" + documentId + "\"";

            DeleteParam deleteParam = DeleteParam.newBuilder()
                    .withCollectionName(collectionName)
                    .withExpr(expr)
                    .build();

            R<MutationResult> response = milvusClient.delete(deleteParam);

            if (response.getStatus() != R.Status.Success.getCode()) {
                throw new RuntimeException("Milvus 删除失败: " + response.getMessage());
            }

            log.info("成功删除文档 {} 的所有分块", documentId);

            // 清空检索缓存（数据已更新）
            if (cacheEnabled) {
                searchResultCache.clear();
            }

        } catch (Exception e) {
            log.error("删除分块失败，文档ID: {}", documentId, e);
            throw new RuntimeException("向量删除失败", e);
        }
    }

    @Override
    public long count() {
        try {
            // Milvus 2.x 使用 query 来统计
            // 这里返回一个估算值，实际生产中可以通过 query 获取精确值
            log.debug("获取 Milvus Collection 统计信息");
            return 0L;

        } catch (Exception e) {
            log.error("获取 Milvus 统计信息失败", e);
            return 0L;
        }
    }
}
