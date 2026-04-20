# RAG 知识库配置文档

## 一、Maven 依赖配置

在 `pom.xml` 中添加以下依赖：

```xml
<!-- PDF 解析 -->
<dependency>
    <groupId>org.apache.pdfbox</groupId>
    <artifactId>pdfbox</artifactId>
    <version>3.0.0</version>
</dependency>

<!-- Word 解析 -->
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi-ooxml</artifactId>
    <version>5.2.3</version>
</dependency>

<!-- Milvus 向量数据库 -->
<dependency>
    <groupId>io.milvus</groupId>
    <artifactId>milvus-sdk-java</artifactId>
    <version>2.3.4</version>
</dependency>

<!-- Spring AI Embedding (可选) -->
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-transformers</artifactId>
</dependency>

<!-- 文件上传 -->
<dependency>
    <groupId>commons-fileupload</groupId>
    <artifactId>commons-fileupload</artifactId>
    <version>1.5</version>
</dependency>
```

## 二、application.yml 配置

```yaml
# 知识库配置
knowledge-base:
  # 向量数据库类型: memory, milvus, pinecone, weaviate
  vector-store-type: memory

  # Embedding 模型配置
  embedding:
    provider: openai  # openai, qwen, local
    model: text-embedding-3-small
    dimension: 1536

  # 文本分块配置
  chunking:
    strategy: intelligent  # fixed, paragraph, intelligent
    chunk-size: 500
    overlap: 50

  # 检索配置
  retrieval:
    default-top-k: 5
    similarity-threshold: 0.7
    enable-rerank: true

# Milvus 配置
milvus:
  host: localhost
  port: 19530
  collection-name: knowledge_base

# 文件上传配置
spring:
  servlet:
    multipart:
      max-file-size: 50MB
      max-request-size: 50MB
```

## 三、向量数据库选型对比

### 1. Milvus（推荐）
- **优点**: 开源、高性能、支持大规模数据、功能完善
- **缺点**: 需要独立部署
- **适用场景**: 生产环境、大规模数据

### 2. Pinecone
- **优点**: 云服务、免运维、易用
- **缺点**: 收费、数据在云端
- **适用场景**: 快速原型、中小规模

### 3. Weaviate
- **优点**: 开源、支持多模态、GraphQL API
- **缺点**: 相对复杂
- **适用场景**: 需要多模态检索

### 4. Chroma
- **优点**: 轻量级、易集成、适合开发
- **缺点**: 性能有限
- **适用场景**: 开发测试、小规模应用

### 5. Qdrant
- **优点**: Rust 编写、高性能、易部署
- **缺点**: 生态相对较小
- **适用场景**: 追求性能的场景

## 四、Embedding 模型选型

### 1. OpenAI Embeddings
- **模型**: text-embedding-3-small (1536维)
- **优点**: 效果好、稳定
- **缺点**: 收费、需要网络

### 2. 通义千问 Embeddings
- **模型**: text-embedding-v1
- **优点**: 中文效果好、价格便宜
- **缺点**: 需要阿里云账号

### 3. 本地模型
- **BGE**: BAAI/bge-large-zh-v1.5 (中文)
- **M3E**: moka-ai/m3e-base (中文)
- **优点**: 免费、隐私、无网络依赖
- **缺点**: 需要本地部署、占用资源

## 五、部署架构

### 开发环境
```
Spring Boot App (内存向量存储)
```

### 生产环境
```
┌─────────────────┐
│  Spring Boot    │
│  Application    │
└────────┬────────┘
         │
    ┌────┴────┐
    │         │
┌───▼───┐ ┌──▼──────┐
│Milvus │ │Embedding│
│Vector │ │ Service │
│  DB   │ │(OpenAI) │
└───────┘ └─────────┘
```

## 六、性能优化建议

### 1. 批量处理
- 批量生成 Embedding（减少 API 调用）
- 批量插入向量数据库

### 2. 缓存策略
- 缓存常见查询的 Embedding
- 缓存热门检索结果

### 3. 异步处理
- 文档导入异步化
- 使用消息队列处理大批量文档

### 4. 索引优化
- Milvus 使用 IVF_FLAT 或 HNSW 索引
- 根据数据规模调整 nprobe 参数

## 七、高级特性

### 1. 混合检索
- 向量检索 + 关键词检索
- 结果融合（RRF）

### 2. 重排序（Rerank）
- 使用 Cross-Encoder 模型
- 提升 Top-K 结果的准确性

### 3. 元数据过滤
- 按文档类型、日期、标签过滤
- 支持复杂查询条件

### 4. 多模态检索
- 支持图片、表格检索
- 文档结构化信息提取
