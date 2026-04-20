# Claude 模型调试指南

## 快速测试步骤

### 1. 启动应用
```bash
mvn spring-boot:run
```

### 2. 测试 Claude API

#### 方法一：使用调试端点（推荐）
启动应用后，在浏览器或使用 curl 访问：

```bash
# 测试 Claude（默认消息"你好"）
curl http://localhost:8080/api/debug/test-claude

# 测试 Claude（自定义消息）
curl "http://localhost:8080/api/debug/test-claude?message=1+1等于几"

# 测试所有可用模型
curl http://localhost:8080/api/debug/test-all

# 查看配置信息
curl http://localhost:8080/api/debug/config
```

#### 方法二：使用模型测试端点
```bash
# 测试 Claude
curl -X POST http://localhost:8080/api/model/test/claude \
  -H "Content-Type: application/json" \
  -d '{"message": "你好"}'

# 查看可用模型
curl http://localhost:8080/api/model/available
```

#### 方法三：使用 Agent 完整流程
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "你好，请介绍一下你自己",
    "model": "claude"
  }'
```

### 3. 运行单元测试

#### 运行真实 Claude 集成测试
```bash
mvn test -Dtest=ClaudeRealIntegrationTest
```

#### 运行直接测试（不需要 Spring 容器）
```bash
mvn test-compile exec:java -Dexec.mainClass="com.agent.ClaudeDirectTest" -Dexec.classpathScope=test
```

## 日志查看

### 控制台日志
启动应用后，所有日志会输出到控制台，包括：
- 详细的 API 调用过程
- HTTP 请求和响应
- 异常堆栈跟踪

### 文件日志
日志文件位置：`logs/spring-ai-agent.log`

## 配置信息

当前 Claude 配置（在 `application.yml` 中）：
```yaml
model:
  claude:
    api-key: VZA2UFS3-22UA-HZN4-E8F3-PBSR62V17B46
    base-url: https://yunyi.rdzhvip.com/claude
    model: claude-3-5-sonnet-20241022
```

## 故障排查

### 如果看不到日志
1. 检查 `logback-spring.xml` 是否存在
2. 确认日志级别设置为 DEBUG：
   ```yaml
   logging:
     level:
       com.agent: DEBUG
   ```

### 如果 API 调用失败
1. 检查网络连接
2. 验证 API key 是否正确
3. 确认 base URL 是否可访问
4. 查看详细错误日志

### 如果测试无法运行
1. 确保已编译：`mvn clean compile test-compile`
2. 检查依赖是否完整：`mvn dependency:tree`
3. 查看 Spring 容器启动日志

## 预期输出示例

成功调用 Claude 后，你应该看到类似的输出：

```json
{
  "success": true,
  "duration": 1234,
  "response": "你好！我是 Claude，一个由 Anthropic 开发的 AI 助手。",
  "finishReason": "stop",
  "toolCalls": 0
}
```

## 下一步

测试成功后，你可以：
1. 添加更多工具定义
2. 测试 Function Calling 功能
3. 集成千问和豆包模型
4. 开发自定义 Agent 逻辑
