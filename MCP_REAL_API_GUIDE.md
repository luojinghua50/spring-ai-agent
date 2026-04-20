# MCP 协议调用三方 API 指南

## 架构说明

真正的 MCP 协议使用场景：

```
┌─────────────────────────────────────────────────────────────┐
│                    Spring Boot Application                   │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │              Agent Layer                             │   │
│  │  - AgentApplicationService                           │   │
│  │  - 使用 allToolsForAgent                             │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓                                    │
│  ┌──────────────────────────────────────────────────────┐   │
│  │              McpClient                               │   │
│  │  - 通过 MCP 协议调用工具                              │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓                                    │
│  ┌──────────────────────────────────────────────────────┐   │
│  │              McpServer (/mcp)                        │   │
│  │  - 暴露内部工具                                       │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓                                    │
│  ┌──────────────────────────────────────────────────────┐   │
│  │         内部工具 (internalToolRepository)            │   │
│  │  - CalculatorTool (直接执行)                         │   │
│  │  - RealWeatherTool (调用三方API)                     │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓                                    │
└──┼──────────────────────────────────────────────────────┼───┘
   │                                                       │
   └───────────────────────────────────────────────────────┘
                          ↓
   ┌──────────────────────────────────────────────────────┐
   │         三方 API (OpenWeatherMap)                     │
   │  - HTTP 直接调用                                      │
   │  - 不经过 MCP 协议                                    │
   └──────────────────────────────────────────────────────┘
```

## 关键点

### 为什么不会循环？

```
Agent → McpClient → McpServer → RealWeatherTool → 三方API (HTTP)
                                      ↑
                                      └─ 直接 HTTP 调用，不再经过 MCP
```

**RealWeatherTool** 直接使用 WebClient 调用 HTTP API，不会再调用 McpClient，因此不会产生循环。

## 配置方式

### 1. 使用模拟数据（默认）

```yaml
third-party:
  weather:
    enabled: false  # 使用 SimpleWeatherTool
```

### 2. 使用真实 API

```yaml
third-party:
  weather:
    api-key: your_openweathermap_api_key
    enabled: true  # 使用 RealWeatherTool
```

## 使用步骤

### 1. 获取 OpenWeatherMap API Key

访问 https://openweathermap.org/api 注册并获取免费 API Key。

### 2. 配置环境变量

```bash
export WEATHER_API_KEY=your_api_key_here
```

或者在 `application.yml` 中直接配置：

```yaml
third-party:
  weather:
    api-key: your_api_key_here
    enabled: true
```

### 3. 启动应用

```bash
mvn spring-boot:run
```

### 4. 测试

**测试 MCP Server（直接调用工具）：**

```bash
curl -X POST http://localhost:8080/mcp \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "id": 1,
    "method": "tools/call",
    "params": {
      "name": "get_weather",
      "arguments": {"city": "Beijing"}
    }
  }'
```

**测试 Agent（通过 MCP Client）：**

```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "今天北京的天气怎么样？",
    "model": "claude"
  }'
```

## 工具实现对比

### SimpleWeatherTool（模拟数据）

```java
@Override
protected String doExecute(String arguments) {
    // 直接返回模拟数据
    return String.format("城市：%s\n温度：25°C\n湿度：60%%\n天气：晴", city);
}
```

### RealWeatherTool（真实 API）

```java
@Override
protected String doExecute(String arguments) {
    // 调用 OpenWeatherMap API
    String response = webClient.get()
        .uri(uriBuilder -> uriBuilder
            .path("/weather")
            .queryParam("q", city)
            .queryParam("appid", apiKey)
            .build())
        .retrieve()
        .bodyToMono(String.class)
        .block();

    // 解析并返回结果
    return parseWeatherData(response);
}
```

## 扩展其他三方 API

按照相同模式，可以添加更多调用三方 API 的工具：

### 示例：数据库查询工具

```java
public class DatabaseTool extends Tool {
    private final JdbcTemplate jdbcTemplate;

    @Override
    protected String doExecute(String arguments) {
        // 直接查询数据库
        return jdbcTemplate.queryForObject(sql, String.class);
    }
}
```

### 示例：翻译工具

```java
public class TranslateTool extends Tool {
    private final WebClient webClient;

    @Override
    protected String doExecute(String arguments) {
        // 调用翻译 API
        return webClient.post()
            .uri("https://api.translator.com/translate")
            .bodyValue(request)
            .retrieve()
            .bodyToMono(String.class)
            .block();
    }
}
```

## 总结

MCP 协议的正确使用方式：

1. ✅ **工具注册到 McpServer**：所有工具都注册到内部 McpServer
2. ✅ **工具直接调用三方 API**：工具实现中直接使用 HTTP 客户端调用外部服务
3. ✅ **不会产生循环**：工具不再调用 McpClient，而是直接调用 HTTP API
4. ✅ **符合 MCP 标准**：Agent 通过 MCP 协议调用工具，工具执行具体逻辑
