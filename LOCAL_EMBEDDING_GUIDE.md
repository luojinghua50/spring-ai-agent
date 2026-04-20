# 本地 Embedding 模型实现指南

## 方案对比

| 方案 | 优点 | 缺点 | 适用场景 |
|------|------|------|----------|
| ONNX Runtime | 性能好、跨平台、易部署 | 需要转换模型 | 生产环境推荐 |
| DJL | Java原生、生态完善 | 依赖较大 | Java技术栈 |
| Python服务 | 模型丰富、易用 | 需要额外服务 | 快速原型 |
| Spring AI Transformers | 集成简单 | 功能有限 | 简单场景 |

## 方案一：ONNX Runtime（推荐）

### 1. Maven 依赖

```xml
<!-- ONNX Runtime -->
<dependency>
    <groupId>com.microsoft.onnxruntime</groupId>
    <artifactId>onnxruntime</artifactId>
    <version>1.16.3</version>
</dependency>

<!-- Tokenizer -->
<dependency>
    <groupId>ai.djl.huggingface</groupId>
    <artifactId>tokenizers</artifactId>
    <version>0.25.0</version>
</dependency>
```

### 2. 模型准备

下载并转换模型（以 BGE-small-zh 为例）：

```bash
# 安装依赖
pip install optimum onnx onnxruntime

# 下载模型
git clone https://huggingface.co/BAAI/bge-small-zh-v1.5

# 转换为 ONNX 格式
python -m optimum.exporters.onnx --model BAAI/bge-small-zh-v1.5 bge-small-zh-onnx/

# 将生成的文件放到项目的 resources/models/ 目录
```

### 3. 实现代码

见下方创建的文件。

## 方案二：DJL (Deep Java Library)

### Maven 依赖

```xml
<!-- DJL Core -->
<dependency>
    <groupId>ai.djl</groupId>
    <artifactId>api</artifactId>
    <version>0.25.0</version>
</dependency>

<!-- PyTorch Engine -->
<dependency>
    <groupId>ai.djl.pytorch</groupId>
    <artifactId>pytorch-engine</artifactId>
    <version>0.25.0</version>
</dependency>

<!-- PyTorch Native (根据系统选择) -->
<dependency>
    <groupId>ai.djl.pytorch</groupId>
    <artifactId>pytorch-native-cpu</artifactId>
    <version>2.0.1</version>
    <scope>runtime</scope>
</dependency>
```

## 方案三：Python 服务（最简单）

### Python 服务端

```python
# embedding_service.py
from flask import Flask, request, jsonify
from sentence_transformers import SentenceTransformer

app = Flask(__name__)
model = SentenceTransformer('BAAI/bge-small-zh-v1.5')

@app.route('/embed', methods=['POST'])
def embed():
    texts = request.json['texts']
    embeddings = model.encode(texts).tolist()
    return jsonify({'embeddings': embeddings})

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000)
```

### Java 客户端

见下方创建的文件。

## 方案四：Spring AI Transformers

### Maven 依赖

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-transformers</artifactId>
</dependency>
```

### 配置

```yaml
spring:
  ai:
    embedding:
      transformer:
        onnx:
          model-uri: classpath:/models/bge-small-zh/model.onnx
          tokenizer-uri: classpath:/models/bge-small-zh/tokenizer.json
```

## 推荐的本地模型

### 中文模型

| 模型 | 维度 | 大小 | 性能 | 推荐场景 |
|------|------|------|------|----------|
| bge-small-zh-v1.5 | 512 | 95MB | ★★★★☆ | 通用场景 |
| bge-base-zh-v1.5 | 768 | 400MB | ★★★★★ | 高质量要求 |
| bge-large-zh-v1.5 | 1024 | 1.3GB | ★★★★★ | 最佳效果 |
| m3e-base | 768 | 400MB | ★★★★☆ | 中文优化 |
| text2vec-base-chinese | 768 | 400MB | ★★★☆☆ | 轻量级 |

### 多语言模型

| 模型 | 维度 | 大小 | 语言支持 |
|------|------|------|----------|
| bge-m3 | 1024 | 2.2GB | 100+ 语言 |
| multilingual-e5-base | 768 | 1.1GB | 100+ 语言 |

## 性能对比

| 方案 | 初始化时间 | 单次推理 | 批量推理(100) | 内存占用 |
|------|-----------|---------|--------------|---------|
| ONNX Runtime | ~2s | ~50ms | ~500ms | ~500MB |
| DJL | ~5s | ~80ms | ~800ms | ~800MB |
| Python服务 | ~10s | ~100ms | ~600ms | ~1GB |
| Spring AI | ~3s | ~60ms | ~600ms | ~600MB |

## 优化建议

1. **模型量化**: 使用 INT8 量化减少模型大小和推理时间
2. **批量处理**: 批量生成 Embedding 提升吞吐量
3. **缓存**: 缓存常见文本的 Embedding
4. **GPU 加速**: 如果有 GPU，使用 CUDA 版本
5. **模型预热**: 启动时预先加载模型

## 部署建议

### 开发环境
- 使用 Python 服务，快速迭代

### 生产环境
- 使用 ONNX Runtime，性能最优
- 或独立部署 Embedding 服务，水平扩展
