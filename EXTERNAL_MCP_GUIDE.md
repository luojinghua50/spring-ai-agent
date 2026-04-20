# 使用外部 MCP 工具避免无限循环

## 问题说明

当 `McpWeatherTool` 通过 `McpClient` 调用内部 `McpServer` 时，会形成无限循环：

```
McpServer → McpWeatherTool → McpClient → McpServer → McpWeatherTool → ...
```

## 解决方案：分层架构

将工具分为两类：

1. **内部工具**：注册到 `McpServer`，直接执行逻辑
   - `CalculatorTool`
   - `SimpleWeatherTool`

2. **外部工具**：不注册到 `McpServer`，调用外部 MCP 服务器
   - `ExternalMcpWeatherTool`

## 架构图

```
┌─────────────────────────────────────────────────────────────┐
│                    Spring Boot Application                   │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │              Agent Layer                             │   │
│  │  - AgentApplicationService                           │   │
│  │  - 使用 allToolsForAgent (内部 + 外部)               │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓                                    │
│  ┌──────────────────────────────────────────────────────┐   │
│  │         内部工具 (internalToolRepository)            │   │
│  │  - CalculatorTool (直接执行)                         │   │
│  │  - SimpleWeatherTool (直接执行)                      │   │
│  └──────────────────────────────────────────────────────┘   │
│                          ↓                                    │
│  ┌──────────────────────────────────────────────────────┐   │
│  │              McpServer (/mcp)                        │   │
│  │  - 只暴露内部工具                                     │   │
│  │  - 供外部系统调用                                     │   │
│  └──────────────────────────────────────────────────────┘   │
│                                                               │
│  ┌──────────────────────────────────────────────────────┐   │
│  │         外部工具 (externalTools)                      │   │
│  │  - ExternalMcpWeatherTool                            │   │
│  │    ↓ (调用外部 MCP 服务器)                            │   │
└──┼──────────────────────────────────────────────────────┼───┘
   │                                                       │
   └───────────────────────────────────────────────────────┘
                          ↓
   ┌──────────────────────────────────────────────────────┐
   │         外部 MCP 服务器 (Node.js)                     │
   │  - 独立部署                                           │
   │  - 调用真实的天气 API                                 │
   └──────────────────────────────────────────────────────┘
```

## 使用步骤

### 1. 启动外部 MCP 服务器

```bash
# 进入项目目录
cd F:\ljh\qudian\qudian\workspace\spring-ai

# 安装依赖
npm install express axios

# 设置环境变量
export WEATHER_API_KEY=your_openweathermap_api_key

# 启动外部 MCP 服务器
node external-weather-mcp-server.js
```

服务器将在 `http://localhost:3000` 启动。

### 2. 配置 Spring Boot 应用

**方式1：使用配置文件**

```bash
# 启用外部工具配置
mvn spring-boot:run -Dspring.profiles.active=external-tool
```

**方式2：修改 application.yml**

```yaml
mcp:
  external:
    enabled: true  # 启用外部 MCP 工具
    weather:
      server-url: http://localhost:3000
```

### 3. 测试

```bash
# 测试内部工具（通过 McpServer）
curl -X POST http://localhost:8080/mcp \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "id": 1,
    "method": "tools/call",
    "params": {
      "name": "calculator",
      "arguments": {"expression": "100 + 200"}
    }
  }'

# 测试 Agent（会使用外部天气工具）
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "今天厦门的天气怎么样？",
    "model": "claude"
  }'
```

## 配置说明

### 默认配置（只使用内部工具）

```yaml
mcp:
  external:
    enabled: false  # 不启用外部工具
```

**工具列表：**
- ✅ CalculatorTool (内部)
- ✅ SimpleWeatherTool (内部，模拟数据)

### 启用外部工具

```yaml
mcp:
  external:
    enabled: true
    weather:
      server-url: http://localhost:3000
```

**工具列表：**
- ✅ CalculatorTool (内部)
- ✅ SimpleWeatherTool (内部，模拟数据)
- ✅ ExternalMcpWeatherTool (外部，真实 API)

**注意：** 当同时存在 `SimpleWeatherTool` 和 `ExternalMcpWeatherTool` 时，它们都叫 `get_weather`，Agent 会使用列表中的第一个。如果想使用外部工具，需要在 `ToolConfig` 中移除 `SimpleWeatherTool`。

## 关键点

### 1. 避免循环的核心

```java
// ToolConfig.java

// ✅ 内部工具 - 注册到 McpServer
@Bean
public ToolRepository internalToolRepository() {
    List<Tool> tools = new ArrayList<>();
    tools.add(new CalculatorTool());
    tools.add(new SimpleWeatherTool());
    return new InMemoryToolRepository(tools);
}

// ✅ 外部工具 - 不注册到 McpServer
@Bean
@ConditionalOnProperty(name = "mcp.external.enabled", havingValue = "true")
public List<Tool> externalTools(...) {
    List<Tool> tools = new ArrayList<>();
    tools.add(new ExternalMcpWeatherTool(weatherServerUrl));
    return tools;
}
```

### 2. McpServer 只暴露内部工具

```java
// McpServer.java
@RestController
@RequestMapping("/mcp")
public class McpServer {

    private final ToolRepository toolRepository;  // 只包含内部工具

    // McpServer 不会暴露外部工具，避免循环
}
```

### 3. Agent 使用所有工具

```java
// AgentApplicationService.java
public AgentApplicationService(
    List<Tool> allToolsForAgent  // 内部 + 外部
) {
    this.allTools = allToolsForAgent;
}
```

## 测试验证

运行测试：

```bash
mvn clean test
```

所有测试应该通过，不会出现无限循环。

## 总结

通过分层架构，我们实现了：

1. ✅ **避免无限循环**：外部工具不注册到 McpServer
2. ✅ **灵活配置**：可以选择使用内部工具或外部工具
3. ✅ **符合 MCP 标准**：外部工具通过标准 MCP 协议通信
4. ✅ **易于扩展**：可以轻松添加更多外部工具
