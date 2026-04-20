# RAG 知识库详细设计方案

## 一、系统架构

### 1.1 整体架构图

```
┌─────────────────────────────────────────────────────────────────┐
│                         用户层                                   │
│                    (Web UI / API Client)                        │
└────────────────────────────┬────────────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────────────┐
│                      接口层 (REST API)                           │
│  - 文档上传接口  - 检索接口  - 管理接口                          │
└────────────────────────────┬────────────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────────────┐
│                      应用服务层                                  │
│  - KnowledgeBaseApplicationService                              │
│  - 文档导入编排  - 检索编排  - 异步任务管理                      │
└────────────────────────────┬────────────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────────────┐
│                      领域服务层                                  │
│  - TextChunkingDomainService (文本分块)                         │
│  - EmbeddingDomainService (向量化)                              │
│  - KnowledgeBaseDomainService (知识库管理)                      │
└────────────────────────────┬────────────────────────────────────┘
                             │
┌────────────────────────────▼────────────────────────────────────┐
│                      基础设施层                                  │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │
│  │ 文档解析器    │  │ 向量数据库    │  │ Embedding API│         │
│  │ PDF/Word/TXT │  │ Milvus/Chroma│  │ OpenAI/Qwen  │         │
│  └──────────────┘  └──────────────┘  └──────────────┘         │
└─────────────────────────────────────────────────────────────────┘
```

### 1.2 数据流程

#### 文档导入流程
```
文件上传 → 文档解析 → 文本分块 → 向量化 → 存储到向量DB
   │          │          │          │           │
   │          │          │          │           └─> 元数据存储
   │          │          │          └─> Embedding API
   │          │          └─> 分块策略选择
   │          └─> 格式识别 (PDF/Word/TXT)
   └─> 文件验证
```

#### 检索流程
```
用户查询 → Query向量化 → 向量检索 → 重排序 → 返回结果
   │           │            │          │         │
   │           │            │          │         └─> 格式化输出
   │           │            │          └─> Rerank模型
   │           │            └─> Top-K相似度计算
   │           └─> Embedding API
   └─> 查询预处理
```

## 二、核心模块详细设计

### 2.1 文档解析模块

#### 支持的文件格式
| 格式 | 解析库 | 特殊处理 |
|------|--------|----------|
| PDF | Apache PDFBox | 表格提取、图片OCR |
| Word | Apache POI | 样式保留、表格处理 |
| TXT | Java IO | 编码检测 |
| Markdown | CommonMark | 结构化解析 |
| HTML | Jsoup | 标签清理 |
| Excel | Apache POI | 按Sheet分块 |

#### 元数据提取
```java
{
  "documentId": "uuid",
  "title": "文档标题",
  "author": "作者",
  "createdDate": "2026-04-17",
  "fileType": "PDF",
  "pageCount": 10,
  "fileSize": 1024000,
  "language": "zh-CN",
  "tags": ["技术", "AI"]
}
```

### 2.2 文本分块模块

#### 分块策略对比

| 策略 | 优点 | 缺点 | 适用场景 |
|------|------|------|----------|
| 固定大小 | 简单、快速 | 可能切断语义 | 通用场景 |
| 句子边界 | 保持完整性 | 长度不均 | 新闻、文章 |
| 段落分块 | 语义完整 | 段落过长 | 书籍、报告 |
| 语义分块 | 最优语义 | 计算复杂 | 高质量要求 |
| Markdown章节 | 结构清晰 | 仅限MD | 技术文档 |

#### 分块参数建议

```yaml
# 通用配置
chunk-size: 500        # 字符数
overlap: 50            # 重叠字符数

# 不同文档类型的最佳配置
pdf:
  chunk-size: 800
  overlap: 100
  strategy: paragraph

word:
  chunk-size: 600
  overlap: 80
  strategy: paragraph

markdown:
  chunk-size: 1000
  overlap: 0
  strategy: section

txt:
  chunk-size: 500
  overlap: 50
  strategy: fixed
```

### 2.3 向量化模块

#### Embedding 模型对比

| 模型 | 维度 | 语言 | 性能 | 成本 |
|------|------|------|------|------|
| text-embedding-3-small | 1536 | 多语言 | ★★★★☆ | $0.02/1M tokens |
| text-embedding-3-large | 3072 | 多语言 | ★★★★★ | $0.13/1M tokens |
| bge-large-zh-v1.5 | 1024 | 中文 | ★★★★☆ | 免费(本地) |
| m3e-base | 768 | 中文 | ★★★☆☆ | 免费(本地) |
| 通义千问 embedding | 1536 | 中文 | ★★★★☆ | ¥0.0007/1K tokens |

#### 批量处理优化

```java
// 批量生成 Embedding，减少 API 调用
public void batchGenerateEmbeddings(List<DocumentChunk> chunks) {
    int batchSize = 100;
    for (int i = 0; i < chunks.size(); i += batchSize) {
        List<DocumentChunk> batch = chunks.subList(
            i,
            Math.min(i + batchSize, chunks.size())
        );

        List<String> texts = batch.stream()
            .map(DocumentChunk::getContent)
            .collect(Collectors.toList());

        // 批量调用 API
        List<float[]> embeddings = embeddingApi.batchEmbed(texts);

        // 设置结果
        for (int j = 0; j < batch.size(); j++) {
            batch.get(j).setEmbedding(embeddings.get(j));
        }
    }
}
```

### 2.4 向量数据库模块

#### Milvus 集合设计

```python
# Collection Schema
{
  "collection_name": "knowledge_base",
  "fields": [
    {
      "name": "id",
      "type": "VARCHAR",
      "max_length": 64,
      "is_primary": true
    },
    {
      "name": "document_id",
      "type": "VARCHAR",
      "max_length": 64
    },
    {
      "name": "content",
      "type": "VARCHAR",
      "max_length": 65535
    },
    {
      "name": "embedding",
      "type": "FLOAT_VECTOR",
      "dim": 1536
    },
    {
      "name": "chunk_index",
      "type": "INT64"
    },
    {
      "name": "metadata",
      "type": "JSON"
    }
  ],
  "index": {
    "type": "HNSW",
    "metric_type": "COSINE",
    "params": {
      "M": 16,
      "efConstruction": 200
    }
  }
}
```

#### 索引类型选择

| 索引类型 | 查询速度 | 内存占用 | 准确率 | 适用场景 |
|----------|----------|----------|--------|----------|
| FLAT | 慢 | 低 | 100% | <10万条 |
| IVF_FLAT | 中 | 中 | 95%+ | 10万-100万 |
| IVF_PQ | 快 | 低 | 90%+ | >100万 |
| HNSW | 很快 | 高 | 99%+ | 对速度要求高 |

### 2.5 检索模块

#### 检索策略

##### 1. 纯向量检索
```java
public List<DocumentChunk> vectorSearch(String query, int topK) {
    float[] queryVector = embeddingService.generateEmbedding(query);
    return vectorStore.search(queryVector, topK);
}
```

##### 2. 混合检索（向量 + 关键词）
```java
public List<DocumentChunk> hybridSearch(String query, int topK) {
    // 向量检索
    List<DocumentChunk> vectorResults = vectorSearch(query, topK * 2);

    // 关键词检索（BM25）
    List<DocumentChunk> keywordResults = keywordSearch(query, topK * 2);

    // 结果融合（RRF - Reciprocal Rank Fusion）
    return fuseResults(vectorResults, keywordResults, topK);
}
```

##### 3. 带重排序的检索
```java
public List<DocumentChunk> searchWithRerank(String query, int topK) {
    // 1. 召回更多候选（topK * 3）
    List<DocumentChunk> candidates = vectorSearch(query, topK * 3);

    // 2. 使用 Cross-Encoder 重排序
    List<DocumentChunk> reranked = rerankService.rerank(query, candidates);

    // 3. 返回 Top-K
    return reranked.subList(0, Math.min(topK, reranked.size()));
}
```

#### 相似度计算

```java
// 余弦相似度
public double cosineSimilarity(float[] a, float[] b) {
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

// 欧氏距离
public double euclideanDistance(float[] a, float[] b) {
    double sum = 0.0;
    for (int i = 0; i < a.length; i++) {
        double diff = a[i] - b[i];
        sum += diff * diff;
    }
    return Math.sqrt(sum);
}
```

## 三、高级特性设计

### 3.1 异步处理

```java
@Service
public class AsyncDocumentProcessor {

    @Async
    public CompletableFuture<String> processDocumentAsync(Document document) {
        try {
            String documentId = knowledgeBaseService.importDocument(document);
            return CompletableFuture.completedFuture(documentId);
        } catch (Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
```

### 3.2 批量导入

```java
public void batchImport(List<MultipartFile> files) {
    ExecutorService executor = Executors.newFixedThreadPool(5);

    List<CompletableFuture<String>> futures = files.stream()
        .map(file -> CompletableFuture.supplyAsync(() -> {
            return uploadDocument(file);
        }, executor))
        .collect(Collectors.toList());

    CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
}
```

### 3.3 查询优化

```java
// 查询缓存
@Cacheable(value = "searchCache", key = "#query + '_' + #topK")
public List<DocumentChunk> search(String query, int topK) {
    return knowledgeBaseService.search(query, topK);
}

// Embedding 缓存
@Cacheable(value = "embeddingCache", key = "#text")
public float[] generateEmbedding(String text) {
    return embeddingApi.embed(text);
}
```

### 3.4 元数据过滤

```java
public List<DocumentChunk> searchWithFilter(SearchQuery query) {
    // 向量检索
    List<DocumentChunk> results = vectorStore.search(query);

    // 元数据过滤
    return results.stream()
        .filter(chunk -> matchesFilters(chunk, query.getFilters()))
        .collect(Collectors.toList());
}

private boolean matchesFilters(DocumentChunk chunk, Map<String, Object> filters) {
    if (filters == null || filters.isEmpty()) {
        return true;
    }

    for (Map.Entry<String, Object> filter : filters.entrySet()) {
        Object value = chunk.getMetadata().get(filter.getKey());
        if (!Objects.equals(value, filter.getValue())) {
            return false;
        }
    }

    return true;
}
```

## 四、部署方案

### 4.1 Docker Compose 部署

```yaml
version: '3.8'

services:
  # Spring Boot 应用
  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - MILVUS_HOST=milvus
      - MILVUS_PORT=19530
    depends_on:
      - milvus

  # Milvus 向量数据库
  milvus:
    image: milvusdb/milvus:latest
    ports:
      - "19530:19530"
    volumes:
      - milvus_data:/var/lib/milvus

  # Milvus 依赖的 etcd
  etcd:
    image: quay.io/coreos/etcd:latest
    environment:
      - ETCD_AUTO_COMPACTION_MODE=revision
      - ETCD_AUTO_COMPACTION_RETENTION=1000

  # Milvus 依赖的 MinIO
  minio:
    image: minio/minio:latest
    environment:
      - MINIO_ACCESS_KEY=minioadmin
      - MINIO_SECRET_KEY=minioadmin

volumes:
  milvus_data:
```

### 4.2 Kubernetes 部署

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: knowledge-base-app
spec:
  replicas: 3
  selector:
    matchLabels:
      app: knowledge-base
  template:
    metadata:
      labels:
        app: knowledge-base
    spec:
      containers:
      - name: app
        image: knowledge-base:latest
        ports:
        - containerPort: 8080
        env:
        - name: MILVUS_HOST
          value: "milvus-service"
        - name: MILVUS_PORT
          value: "19530"
```

## 五、性能优化建议

### 5.1 导入性能优化

1. **并行处理**: 多线程处理文档解析和分块
2. **批量插入**: 批量插入向量数据库（每批1000条）
3. **异步化**: 文档导入异步处理，立即返回任务ID
4. **流式处理**: 大文件流式读取，避免内存溢出

### 5.2 检索性能优化

1. **索引优化**: 使用 HNSW 索引，调整 M 和 efConstruction 参数
2. **缓存策略**: 缓存热门查询和 Embedding
3. **预加载**: 预加载常用文档的向量
4. **分片**: 大规模数据分片存储

### 5.3 成本优化

1. **Embedding 缓存**: 避免重复生成相同文本的向量
2. **批量调用**: 批量调用 Embedding API，降低成本
3. **本地模型**: 考虑使用本地 Embedding 模型
4. **压缩**: 使用 PQ 压缩减少存储成本

## 六、监控和运维

### 6.1 关键指标

```java
@Component
public class KnowledgeBaseMetrics {

    @Autowired
    private MeterRegistry meterRegistry;

    // 文档导入耗时
    public void recordImportTime(long milliseconds) {
        meterRegistry.timer("kb.import.time").record(milliseconds, TimeUnit.MILLISECONDS);
    }

    // 检索耗时
    public void recordSearchTime(long milliseconds) {
        meterRegistry.timer("kb.search.time").record(milliseconds, TimeUnit.MILLISECONDS);
    }

    // 文档数量
    public void recordDocumentCount(long count) {
        meterRegistry.gauge("kb.document.count", count);
    }
}
```

### 6.2 日志记录

```java
log.info("文档导入开始: documentId={}, filename={}", documentId, filename);
log.info("文本分块完成: documentId={}, chunkCount={}", documentId, chunks.size());
log.info("向量生成完成: documentId={}, duration={}ms", documentId, duration);
log.info("检索完成: query={}, topK={}, resultCount={}, duration={}ms",
    query, topK, results.size(), duration);
```

## 七、测试方案

### 7.1 单元测试

```java
@Test
public void testTextChunking() {
    Document document = createTestDocument();
    List<DocumentChunk> chunks = chunkingService.chunkByFixedSize(document, 500, 50);

    assertThat(chunks).isNotEmpty();
    assertThat(chunks.get(0).getContent()).hasSize(500);
}
```

### 7.2 集成测试

```java
@SpringBootTest
public class KnowledgeBaseIntegrationTest {

    @Test
    public void testEndToEndFlow() {
        // 1. 上传文档
        String documentId = uploadDocument(testFile);

        // 2. 等待处理完成
        await().atMost(30, SECONDS).until(() -> isProcessed(documentId));

        // 3. 检索
        List<DocumentChunk> results = search("测试查询", 5);

        assertThat(results).isNotEmpty();
    }
}
```

## 八、常见问题和解决方案

### Q1: 如何处理超长文档？
A: 使用流式处理，分批读取和处理，避免一次性加载到内存。

### Q2: 如何提高检索准确率？
A: 1) 优化分块策略 2) 使用重排序 3) 混合检索 4) 调整相似度阈值

### Q3: 如何处理多语言文档？
A: 使用多语言 Embedding 模型，或针对不同语言使用专门的模型。

### Q4: 如何实现增量更新？
A: 1) 记录文档版本 2) 删除旧版本的向量 3) 重新导入新版本

### Q5: 如何保证数据安全？
A: 1) 敏感信息脱敏 2) 访问权限控制 3) 数据加密存储
