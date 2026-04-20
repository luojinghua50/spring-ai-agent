package com.agent.infrastructure.vectorstore.config;

import io.milvus.client.MilvusServiceClient;
import io.milvus.grpc.DataType;
import io.milvus.param.IndexType;
import io.milvus.param.MetricType;
import io.milvus.param.R;
import io.milvus.param.RpcStatus;
import io.milvus.param.collection.*;
import io.milvus.param.index.CreateIndexParam;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Milvus Collection 初始化
 *
 * 在应用启动时自动创建 Collection 和索引
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "vector.store.type", havingValue = "milvus", matchIfMissing = true)
public class MilvusCollectionInitializer implements CommandLineRunner {

    private final MilvusServiceClient milvusClient;

    @Value("${milvus.collection.name:knowledge_base}")
    private String collectionName;

    @Value("${milvus.collection.dimension:1536}")
    private int dimension;

    @Override
    public void run(String... args) {
        log.info("开始初始化 Milvus Collection: {}", collectionName);

        try {
            // 检查 Collection 是否存在
            R<Boolean> hasCollection = milvusClient.hasCollection(
                    HasCollectionParam.newBuilder()
                            .withCollectionName(collectionName)
                            .build()
            );

            if (hasCollection.getData()) {
                log.info("Collection {} 已存在", collectionName);
                return;
            }

            // 创建 Collection
            createCollection();

            // 创建索引
            createIndex();

            // 加载 Collection
            loadCollection();

            log.info("Milvus Collection 初始化完成");

        } catch (Exception e) {
            log.error("Milvus Collection 初始化失败", e);
            throw new RuntimeException("Milvus 初始化失败", e);
        }
    }

    /**
     * 创建 Collection
     */
    private void createCollection() {
        log.info("创建 Collection: {}", collectionName);

        FieldType idField = FieldType.newBuilder()
                .withName("id")
                .withDataType(DataType.VarChar)
                .withMaxLength(256)
                .withPrimaryKey(true)
                .build();

        FieldType documentIdField = FieldType.newBuilder()
                .withName("document_id")
                .withDataType(DataType.VarChar)
                .withMaxLength(256)
                .build();

        FieldType contentField = FieldType.newBuilder()
                .withName("content")
                .withDataType(DataType.VarChar)
                .withMaxLength(65535)
                .build();

        FieldType chunkIndexField = FieldType.newBuilder()
                .withName("chunk_index")
                .withDataType(DataType.Int32)
                .build();

        FieldType embeddingField = FieldType.newBuilder()
                .withName("embedding")
                .withDataType(DataType.FloatVector)
                .withDimension(dimension)
                .build();

        CreateCollectionParam createParam = CreateCollectionParam.newBuilder()
                .withCollectionName(collectionName)
                .withDescription("知识库向量存储")
                .withFieldTypes(Arrays.asList(
                        idField,
                        documentIdField,
                        contentField,
                        chunkIndexField,
                        embeddingField
                ))
                .build();

        R<RpcStatus> response = milvusClient.createCollection(createParam);
        if (response.getStatus() != R.Status.Success.getCode()) {
            throw new RuntimeException("创建 Collection 失败: " + response.getMessage());
        }

        log.info("Collection 创建成功");
    }

    /**
     * 创建向量索引
     */
    private void createIndex() {
        log.info("创建向量索引");

        CreateIndexParam indexParam = CreateIndexParam.newBuilder()
                .withCollectionName(collectionName)
                .withFieldName("embedding")
                .withIndexType(IndexType.IVF_FLAT)
                .withMetricType(MetricType.L2)
                .withExtraParam("{\"nlist\":1024}")
                .withSyncMode(Boolean.TRUE)
                .build();

        R<RpcStatus> response = milvusClient.createIndex(indexParam);
        if (response.getStatus() != R.Status.Success.getCode()) {
            throw new RuntimeException("创建索引失败: " + response.getMessage());
        }

        log.info("向量索引创建成功");
    }

    /**
     * 加载 Collection 到内存
     */
    private void loadCollection() {
        log.info("加载 Collection 到内存");

        R<RpcStatus> response = milvusClient.loadCollection(
                LoadCollectionParam.newBuilder()
                        .withCollectionName(collectionName)
                        .build()
        );

        if (response.getStatus() != R.Status.Success.getCode()) {
            throw new RuntimeException("加载 Collection 失败: " + response.getMessage());
        }

        log.info("Collection 加载成功");
    }
}
