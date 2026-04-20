# Claude Code 快速参考

## 一键测试

```bash
# Linux/Mac
chmod +x test-claude-code.sh
./test-claude-code.sh sk-ant-your-api-key

# Windows
test-claude-code.bat sk-ant-your-api-key
```

## 动态配置（无需重启）

### 设置API密钥
```bash
curl -X POST http://localhost:8080/api/config/claude-code/api-key \
  -H "Content-Type: application/json" \
  -d '{"apiKey": "sk-ant-your-api-key"}'
```

### 切换模型
```bash
curl -X POST http://localhost:8080/api/config/claude-code/model \
  -H "Content-Type: application/json" \
  -d '{"model": "claude-opus-4-6"}'
```

### 查看配置
```bash
curl http://localhost:8080/api/config/claude-code
```

### 批量配置
```bash
curl -X POST http://localhost:8080/api/config/claude-code/batch \
  -H "Content-Type: application/json" \
  -d '{
    "apiKey": "sk-ant-your-api-key",
    "model": "claude-opus-4-6",
    "baseUrl": "https://api.anthropic.com/v1"
  }'
```

## 使用示例

### 基本对话
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "你好", "model": "claude-code"}'
```

### 工具调用
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "计算 123 * 456", "model": "claude-code"}'
```

### 多轮对话
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我叫张三",
    "model": "claude-code",
    "conversationId": "conv-123"
  }'
```

## 支持的模型

| 模型 | 说明 |
|------|------|
| claude-opus-4-6 | 最强大 |
| claude-sonnet-4-6 | 平衡 |
| claude-3-5-sonnet-20241022 | Claude 3.5 |

## 配置接口

| 接口 | 方法 | 说明 |
|------|------|------|
| /api/config/claude-code/api-key | POST | 设置API密钥 |
| /api/config/claude-code/model | POST | 切换模型 |
| /api/config/claude-code/base-url | POST | 设置Base URL |
| /api/config/claude-code/batch | POST | 批量配置 |
| /api/config/claude-code | GET | 查看配置 |

## 环境变量

```bash
export CLAUDE_CODE_API_KEY=sk-ant-your-key
export CLAUDE_CODE_MODEL=claude-opus-4-6
export CLAUDE_CODE_BASE_URL=https://api.anthropic.com/v1
export CLAUDE_CODE_MAX_TOKENS=4096
```

## 完整文档

详细说明请查看 [CLAUDE_CODE_GUIDE.md](CLAUDE_CODE_GUIDE.md)
