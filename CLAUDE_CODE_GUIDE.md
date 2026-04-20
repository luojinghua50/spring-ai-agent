# Claude Code 集成指南

## 概述

Claude Code是一个专门的Claude模型适配器，支持动态配置API密钥和参数，无需重启应用即可更新配置。

## 特性

- ✅ 支持动态配置API密钥
- ✅ 支持自定义Base URL
- ✅ 支持自定义模型名称（claude-opus-4-6等）
- ✅ 支持Function Calling工具调用
- ✅ 无需重启应用即可更新配置

## 配置方式

### 方式1: 环境变量配置（推荐）

```bash
# Windows
set CLAUDE_CODE_API_KEY=sk-ant-your-api-key
set CLAUDE_CODE_BASE_URL=https://api.anthropic.com/v1
set CLAUDE_CODE_MODEL=claude-opus-4-6
set CLAUDE_CODE_MAX_TOKENS=4096

# Linux/Mac
export CLAUDE_CODE_API_KEY=sk-ant-your-api-key
export CLAUDE_CODE_BASE_URL=https://api.anthropic.com/v1
export CLAUDE_CODE_MODEL=claude-opus-4-6
export CLAUDE_CODE_MAX_TOKENS=4096
```

### 方式2: 配置文件

编辑 `application.yml`:

```yaml
models:
  claude-code:
    api-key: sk-ant-your-api-key
    base-url: https://api.anthropic.com/v1
    model: claude-opus-4-6
    max-tokens: 4096
```

### 方式3: 动态API配置（无需重启）

#### 3.1 设置API密钥

```bash
curl -X POST http://localhost:8080/api/config/claude-code/api-key \
  -H "Content-Type: application/json" \
  -d '{"apiKey": "sk-ant-your-api-key"}'
```

响应:
```json
{
  "status": "success",
  "message": "Claude Code API密钥已更新"
}
```

#### 3.2 设置Base URL

```bash
curl -X POST http://localhost:8080/api/config/claude-code/base-url \
  -H "Content-Type: application/json" \
  -d '{"baseUrl": "https://api.anthropic.com/v1"}'
```

#### 3.3 设置模型名称

```bash
curl -X POST http://localhost:8080/api/config/claude-code/model \
  -H "Content-Type: application/json" \
  -d '{"model": "claude-opus-4-6"}'
```

#### 3.4 批量配置

```bash
curl -X POST http://localhost:8080/api/config/claude-code/batch \
  -H "Content-Type: application/json" \
  -d '{
    "apiKey": "sk-ant-your-api-key",
    "baseUrl": "https://api.anthropic.com/v1",
    "model": "claude-opus-4-6"
  }'
```

#### 3.5 查看当前配置

```bash
curl http://localhost:8080/api/config/claude-code
```

响应:
```json
{
  "status": "success",
  "model": "claude-opus-4-6",
  "baseUrl": "https://api.anthropic.com/v1",
  "maxTokens": "4096",
  "apiKeyConfigured": "是"
}
```

## 使用示例

### 基本对话

```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "你好，请介绍一下你自己",
    "model": "claude-code"
  }'
```

### 使用工具（计算器）

```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "帮我计算 123 * 456",
    "model": "claude-code"
  }'
```

### 使用工具（天气查询）

```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "北京今天天气怎么样？",
    "model": "claude-code"
  }'
```

### 多轮对话（带记忆）

```bash
# 第一轮
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我叫张三",
    "model": "claude-code",
    "conversationId": "conv-123"
  }'

# 第二轮（会记住之前的对话）
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "我叫什么名字？",
    "model": "claude-code",
    "conversationId": "conv-123"
  }'
```

## 支持的模型

Claude Code支持以下模型（通过动态配置切换）：

| 模型ID | 说明 |
|--------|------|
| claude-opus-4-6 | Claude Opus 4.6（最强大） |
| claude-sonnet-4-6 | Claude Sonnet 4.6（平衡） |
| claude-3-5-sonnet-20241022 | Claude 3.5 Sonnet |
| claude-3-opus-20240229 | Claude 3 Opus |

切换模型:
```bash
curl -X POST http://localhost:8080/api/config/claude-code/model \
  -H "Content-Type: application/json" \
  -d '{"model": "claude-sonnet-4-6"}'
```

## API接口文档

### 配置管理接口

#### POST /api/config/claude-code/api-key
设置API密钥

**请求**:
```json
{
  "apiKey": "sk-ant-your-api-key"
}
```

#### POST /api/config/claude-code/base-url
设置Base URL

**请求**:
```json
{
  "baseUrl": "https://api.anthropic.com/v1"
}
```

#### POST /api/config/claude-code/model
设置模型名称

**请求**:
```json
{
  "model": "claude-opus-4-6"
}
```

#### POST /api/config/claude-code/batch
批量配置

**请求**:
```json
{
  "apiKey": "sk-ant-your-api-key",
  "baseUrl": "https://api.anthropic.com/v1",
  "model": "claude-opus-4-6"
}
```

#### GET /api/config/claude-code
获取当前配置

**响应**:
```json
{
  "status": "success",
  "model": "claude-opus-4-6",
  "baseUrl": "https://api.anthropic.com/v1",
  "maxTokens": "4096",
  "apiKeyConfigured": "是"
}
```

### 聊天接口

#### POST /api/agent/chat
使用Claude Code进行对话

**请求**:
```json
{
  "message": "你的问题",
  "model": "claude-code",
  "conversationId": "可选的对话ID"
}
```

**响应**:
```json
{
  "response": "Claude Code的回复",
  "model": "claude-code",
  "toolCalls": [...],
  "steps": [...]
}
```

## 完整使用流程

### 1. 启动应用

```bash
# 不配置API密钥也可以启动
mvn spring-boot:run
```

### 2. 动态配置API密钥

```bash
curl -X POST http://localhost:8080/api/config/claude-code/api-key \
  -H "Content-Type: application/json" \
  -d '{"apiKey": "sk-ant-your-api-key"}'
```

### 3. 开始使用

```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "你好",
    "model": "claude-code"
  }'
```

### 4. 随时更新配置（无需重启）

```bash
# 切换到更强大的模型
curl -X POST http://localhost:8080/api/config/claude-code/model \
  -H "Content-Type: application/json" \
  -d '{"model": "claude-opus-4-6"}'
```

## 与标准Claude的区别

| 特性 | claude | claude-code |
|------|--------|-------------|
| 动态配置API密钥 | ❌ | ✅ |
| 动态切换模型 | ❌ | ✅ |
| 动态修改Base URL | ❌ | ✅ |
| 配置查询接口 | ❌ | ✅ |
| Function Calling | ✅ | ✅ |
| 对话记忆 | ✅ | ✅ |

## 常见问题

### Q: 如何获取Claude API密钥？
A: 访问 https://console.anthropic.com/ 注册并获取API密钥。

### Q: 动态配置后需要重启吗？
A: 不需要，配置立即生效。

### Q: 可以同时使用claude和claude-code吗？
A: 可以，它们是独立的模型提供者。

### Q: 如何验证API密钥是否配置成功？
A: 调用 `GET /api/config/claude-code` 查看配置状态。

### Q: 支持哪些Claude模型？
A: 支持所有Anthropic官方模型，包括Claude 3和Claude 4系列。

## 安全建议

1. **不要在日志中打印API密钥**
2. **使用HTTPS部署生产环境**
3. **限制配置接口的访问权限**
4. **定期轮换API密钥**
5. **使用环境变量而非硬编码**

## 示例脚本

创建 `test-claude-code.sh`:

```bash
#!/bin/bash

BASE_URL="http://localhost:8080"

echo "1. 配置Claude Code API密钥..."
curl -X POST "${BASE_URL}/api/config/claude-code/api-key" \
  -H "Content-Type: application/json" \
  -d '{"apiKey": "sk-ant-your-api-key"}'
echo -e "\n"

echo "2. 查看配置..."
curl "${BASE_URL}/api/config/claude-code"
echo -e "\n"

echo "3. 测试对话..."
curl -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "你好，请介绍一下你自己",
    "model": "claude-code"
  }'
echo -e "\n"

echo "4. 测试工具调用..."
curl -X POST "${BASE_URL}/api/agent/chat" \
  -H "Content-Type: application/json" \
  -d '{
    "message": "帮我计算 999 * 888",
    "model": "claude-code"
  }'
echo -e "\n"
```

## 技术实现

Claude Code Provider的核心特性：

1. **动态API密钥管理**: 使用内存变量存储动态配置，优先级高于配置文件
2. **WebClient动态重建**: Base URL变更时重新构建WebClient
3. **配置查询接口**: 提供REST API查询当前配置状态
4. **线程安全**: 使用Spring单例Bean保证线程安全

## 更新日志

- **v1.0.0** (2026-04-15)
  - 初始版本
  - 支持动态配置API密钥
  - 支持动态切换模型
  - 支持Function Calling
  - 支持对话记忆

## 反馈与支持

如有问题或建议，请提交Issue或查看主文档。
