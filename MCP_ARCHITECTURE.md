# MCP 架构说明

## 架构概览

```
┌─────────────────────────────────────────────────────────────┐
│                         用户请求                              │
│              "今天厦门的天气怎么样？"                          │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                    Claude Agent                              │
│  - 分析用户意图                                               │
│  - 决定是否需要调用工具                                        │
│  - 生成 Function Calling                                     │
└─────────────────────────────────────────────────────────────┘
                              ↓
                  Function Call: get_weather(city="厦门")
                              ↓
┌─────────────────────────────────────────────────────────────┐
│              AgentExecutionDomainService                     │
│  - 接收 Function Call                                        │
│  - 调用对应的工具                                             │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                    ToolRepository                            │
│  - 管理所有注册的工具                                          │
│  - 根据名称查找工具                                            │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                  具体的 Tool 实现                             │
│  - WeatherTool: 天气查询                                     │
│  - CalculatorTool: 计算器                                    │
│  - 其他自定义工具...                                          │
└─────────────────────────────────────────────────────────────┘
                              ↓
                    返回结果: "厦门的天气：晴，温度25°C"
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                    Claude Agent                              │
│  - 接收工具执行结果                                            │
│  - 整合到回答中                                                │
│  - 返回给用户                                                  │
└─────────────────────────────────────────────────────────────┘
```

## MCP Server 的作用

`McpServer` 是一个 **REST API 端点**，它：

1. **暴露 MCP 协议接口** - 提供标准的 JSON-RPC 2.0 接口
2. **管理所有工具** - 通过 `ToolRepository` 访问所有注册的工具
3. **执行工具调用** - 接收请求，查找工具，执行并返回结果
4. **提供工具列表** - 支持 `tools/list` 方法列出所有可用工具

### McpServer 端点

```
POST /mcp
- 处理 MCP 协议请求
- 支持 tools/list 和 tools/call

GET /mcp/health
- 健康检查

GET /mcp/tools
- 获取工具列表（简化版）
```

## MCP Client 的作用

`McpClient` 用于：

1. **内部模式**（默认）- 调用本地的 `McpServer`
2. **外部模式** - 调用远程的 MCP 服务器（如 Node.js 实现的天气服务）

### 配置

```yaml
mcp:
  client:
    use-internal: true  # true: 使用内部McpServer, false: 使用外部服务器
```

## 两种使用模式

### 模式一：内部 MCP Server（推荐）

所有工具都在 Spring Boot 应用内部管理和执行。

```
Claude → AgentExecutionService → ToolRepository → Tool.execute()
```

**优点：**
- 简单，无需外部依赖
- 性能好，本地调用
- 易于调试

**配置：**
```yaml
mcp:
  client:
    use-internal: true
```

### 模式二：外部 MCP Server

工具通过外部 MCP 服务器执行（如 Node.js 天气服务）。

```
Claude → AgentExecutionService → McpClient → 外部MCP Server → 真实API
```

**优点：**
- 可以使用其他语言实现的工具
- 可以调用需要特殊环境的 API
- 工具可以独立部署和扩展

**配置：**
```yaml
mcp:
  client:
    use-internal: false
  weather:
    server-url: http://external-mcp-server:3000
```

## 工具注册流程

1. **创建工具类** - 继承 `Tool` 抽象类
   ```java
   public class WeatherTool extends Tool {
       @Override
       protected String doExecute(String arguments) {
           // 实现工具逻辑
       }
   }
   ```

2. **注册到 ToolRepository** - 在 `ToolConfig` 中注册
   ```java
   @Bean
   public ToolRepository toolRepository() {
       List<Tool> tools = new ArrayList<>();
       tools.add(new WeatherTool());
       tools.add(new CalculatorTool());
       return new InMemoryToolRepository(tools);
   }
   ```

3. **自动暴露** - `McpServer` 自动暴露所有注册的工具

## 测试 MCP Server

### 1. 启动应用
```bash
mvn spring-boot:run
```

### 2. 测试健康检查
```bash
curl http://localhost:8080/mcp/health
```

### 3. 列出所有工具
```bash
curl -X POST http://localhost:8080/mcp \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "id": 1,
    "method": "tools/list"
  }'
```

### 4. 调用工具
```bash
curl -X POST http://localhost:8080/mcp \
  -H "Content-Type: application/json" \
  -d '{
    "jsonrpc": "2.0",
    "id": 2,
    "method": "tools/call",
    "params": {
      "name": "get_weather",
      "arguments": {
        "city": "厦门"
      }
    }
  }'
```

### 5. 通过 Agent 测试
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "今天厦门的天气怎么样？",
    "model": "claude"
  }'
```

## 完整的调用流程示例

```
1. 用户: "今天厦门的天气怎么样？"
   ↓
2. Claude 分析: 需要调用 get_weather 工具
   ↓
3. Function Call: {
     "name": "get_weather",
     "arguments": {"city": "厦门"}
   }
   ↓
4. AgentExecutionService 接收 Function Call
   ↓
5. 查找工具: toolRepository.findByName("get_weather")
   ↓
6. 执行工具: weatherTool.execute('{"city":"厦门"}')
   ↓
7. 工具返回: "厦门的天气：晴，温度25°C，湿度65%"
   ↓
8. Claude 整合结果: "根据查询，厦门今天天气晴朗，温度25°C，湿度65%。"
   ↓
9. 返回给用户
```

## 添加新工具

### 1. 创建工具类
```java
public class StockTool extends Tool {
    public StockTool() {
        super(
            "get_stock",
            "查询股票价格",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "symbol", Map.of(
                        "type", "string",
                        "description", "股票代码"
                    )
                ),
                "required", new String[]{"symbol"}
            )
        );
    }

    @Override
    protected String doExecute(String arguments) {
        Map<String, Object> args = parseArguments(arguments);
        String symbol = (String) args.get("symbol");
        // 实现股票查询逻辑
        return "股票 " + symbol + " 当前价格: $150.00";
    }
}
```

### 2. 注册工具
```java
@Bean
public ToolRepository toolRepository() {
    List<Tool> tools = new ArrayList<>();
    tools.add(new WeatherTool());
    tools.add(new CalculatorTool());
    tools.add(new StockTool());  // 添加新工具
    return new InMemoryToolRepository(tools);
}
```

### 3. 测试
```bash
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "查询苹果公司的股票价格",
    "model": "claude"
  }'
```

## 总结

- **McpServer**: 管理和执行所有工具的 REST API
- **McpClient**: 可选的客户端，用于调用外部 MCP 服务器
- **ToolRepository**: 工具注册中心
- **Tool**: 具体的工具实现

默认情况下，所有工具都在内部执行，无需外部依赖。如果需要调用外部服务，可以配置 `McpClient` 使用外部模式。
