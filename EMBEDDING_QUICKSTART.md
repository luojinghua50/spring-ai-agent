# 本地 Embedding 模型快速开始指南

## 方案选择

### 推荐方案：Python 服务（最简单）

**优点**：
- 5分钟快速启动
- 模型丰富，易于切换
- 支持 GPU 加速
- 开发调试方便

**步骤**：

1. **安装依赖**
```bash
pip install flask sentence-transformers torch
```

2. **启动服务**
```bash
python embedding_service.py
```

3. **配置 Spring Boot**
```yaml
embedding:
  provider: python
  python:
    service-url: http://localhost:5000
    dimension: 512
```

4. **测试**
```bash
curl -X POST http://localhost:5000/embed \
  -H "Content-Type: application/json" \
  -d '{"texts": ["你好世界"]}'
```

### 生产方案：ONNX Runtime

**优点**：
- 性能最优
- 无需额外服务
- 部署简单

**步骤**：

1. **运行部署脚本**
```bash
chmod +x setup_local_embedding.sh
./setup_local_embedding.sh
```

2. **添加 Maven 依赖**
```xml
<dependency>
    <groupId>com.microsoft.onnxruntime</groupId>
    <artifactId>onnxruntime</artifactId>
    <version>1.16.3</version>
</dependency>

<dependency>
    <groupId>ai.djl.huggingface</groupId>
    <artifactId>tokenizers</artifactId>
    <version>0.25.0</version>
</dependency>
```

3. **配置**
```yaml
embedding:
  provider: onnx
  onnx:
    model-path: models/bge-small-zh/model.onnx
    tokenizer-path: models/bge-small-zh/tokenizer.json
    dimension: 512
```

## 模型推荐

### 中文场景

| 模型 | 维度 | 大小 | 性能 | 推荐指数 |
|------|------|------|------|----------|
| bge-small-zh-v1.5 | 512 | 95MB | ★★★★☆ | ★★★★★ |
| bge-base-zh-v1.5 | 768 | 400MB | ★★★★★ | ★★★★☆ |
| m3e-base | 768 | 400MB | ★★★★☆ | ★★★★☆ |

**推荐**: `bge-small-zh-v1.5` - 性能和效果的最佳平衡

### 多语言场景

| 模型 | 维度 | 语言 | 推荐指数 |
|------|------|------|----------|
| bge-m3 | 1024 | 100+ | ★★★★★ |
| multilingual-e5-base | 768 | 100+ | ★★★★☆ |

## 完整使用示例

### 1. 启动 Python 服务

```bash
# 安装
pip install flask sentence-transformers

# 启动
python embedding_service.py

# 输出:
# 加载模型: BAAI/bge-small-zh-v1.5
# 模型加载完成
# * Running on http://0.0.0.0:5000
```

### 2. 配置 Spring Boot

```yaml
# application.yml
embedding:
  provider: python
  python:
    service-url: http://localhost:5000
    dimension: 512
```

### 3. 使用

```java
@Autowired
private EmbeddingDomainService embeddingService;

public void example() {
    // 生成单个向量
    float[] embedding = embeddingService.generateEmbedding("人工智能");

    // 批量生成
    List<DocumentChunk> chunks = ...;
    embeddingService.generateEmbeddingsForChunks(chunks);
}
```

### 4. 测试

```bash
# 运行测试
mvn test -Dtest=EmbeddingProviderTest
```

## 性能对比

### 单次推理（毫秒）

| 模型 | Python服务 | ONNX Runtime | OpenAI API |
|------|-----------|--------------|------------|
| bge-small-zh | 50ms | 30ms | 200ms |
| bge-base-zh | 80ms | 50ms | 200ms |

### 批量推理（100个文本）

| 模型 | Python服务 | ONNX Runtime | OpenAI API |
|------|-----------|--------------|------------|
| bge-small-zh | 600ms | 400ms | 2000ms |
| bge-base-zh | 1000ms | 700ms | 2000ms |

## 常见问题

### Q1: 模型下载慢怎么办？

使用国内镜像：
```bash
export HF_ENDPOINT=https://hf-mirror.com
```

### Q2: 内存不足？

使用更小的模型：
- bge-small-zh-v1.5 (95MB)
- 或使用量化模型

### Q3: 如何使用 GPU？

Python 服务自动使用 GPU（如果可用）：
```python
# 检查
import torch
print(torch.cuda.is_available())
```

### Q4: 如何切换模型？

修改 `embedding_service.py`:
```python
MODEL_NAME = 'BAAI/bge-base-zh-v1.5'  # 改为其他模型
```

## Docker 部署

```dockerfile
FROM python:3.9-slim

WORKDIR /app

RUN pip install flask sentence-transformers torch

COPY embedding_service.py .

EXPOSE 5000

CMD ["python", "embedding_service.py"]
```

```bash
# 构建
docker build -t embedding-service .

# 运行
docker run -p 5000:5000 embedding-service
```

## 监控

```bash
# 健康检查
curl http://localhost:5000/health

# 查看可用模型
curl http://localhost:5000/models
```

## 下一步

1. 启动 Python 服务
2. 配置 application.yml
3. 运行测试验证
4. 开始使用 RAG 知识库

有问题查看 `LOCAL_EMBEDDING_GUIDE.md` 获取更多详情。
