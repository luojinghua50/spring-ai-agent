# Function Calling vs MCP 协议

## 核心区别

**Function Calling** 和 **MCP** 是两个不同层级的协议，解决不同的问题。

### 简单类比

```
Function Calling = HTTP（应用层协议）
MCP = gRPC/REST API（服务间通信协议）

它们可以组合使用！
```

## Function Calling

### 定义

**Function Calling 是 LLM 与应用代码之间的协议，定义了 LLM 如何请求调用工具。**

### 解决的问题

```
问题：LLM 如何告诉应用"我需要调用某个工具"？

解决：
1. 应用告诉 LLM 有哪些工具可用（工具定义）
2. LLM 分析用户输入，决定是否需要工具
3. LLM 返回工具调用请求（标准格式）
4. 应用执行工具，返回结果
5. LLM 生成最终回复
```

### 架构图

```
┌─────────────────────────────────────────────────────────────┐
│                    Function Calling                          │
└─────────────────────────────────────────────────────────────┘

用户："北京天气怎么样？"
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 1：应用发送请求给 LLM                                   │
│ {                                                            │
│   "messages": [{"role": "user", "content": "北京天气?"}],    │
│   "tools": [                                                 │
│     {                                                        │
│       "name": "get_weather",                                 │
│       "description": "查询天气",                             │
│       "parameters": {...}                                    │
│     }                                                        │
│   ]                                                          │
│ }                                                            │
└─────────────────────────────────────────────────────────────┘
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 2：LLM 返回工具调用请求                                 │
│ {                                                            │
│   "tool_calls": [                                            │
│     {                                                        │
│       "function": {                                          │
│         "name": "get_weather",                               │
│         "arguments": "{\"city\": \"北京\"}"                  │
│       }                                                      │
│     }                                                        │
│   ]                                                          │
│ }                                                            │
└─────────────────────────────────────────────────────────────┘
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 3：应用执行工具（在应用代码中）                         │
│ String result = weatherTool.execute("{\"city\": \"北京\"}"); │
│ // 返回："晴天，25°C"                                        │
└─────────────────────────────────────────────────────────────┘
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 4：应用把结果返回给 LLM                                 │
│ {                                                            │
│   "role": "tool",                                            │
│   "content": "晴天，25°C"                                    │
│ }                                                            │
└─────────────────────────────────────────────────────────────┘
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 5：LLM 生成最终回复                                     │
│ "北京今天是晴天，温度 25°C。"                                │
└─────────────────────────────────────────────────────────────┘
```

### 关键特点

| 特点 | 说明 |
|------|------|
| **范围** | LLM ↔ 应用代码 |
| **职责** | LLM 如何请求调用工具 |
| **工具位置** | 在应用代码中 |
| **工具定义** | 每次请求都要传递 |
| **标准化** | OpenAI、Claude 等各有实现 |
| **跨进程** | 否（LLM 和应用通过 API 通信） |

## MCP (Model Context Protocol)

### 定义

**MCP 是工具服务器与客户端之间的通信协议，定义了如何管理和调用远程工具。**

### 解决的问题

```
问题：工具如何组织、管理、跨进程调用？

解决：
1. 工具在独立的 MCP Server 中
2. 通过标准化的 JSON-RPC 2.0 协议通信
3. 支持工具发现（tools/list）
4. 支持工具调用（tools/call）
5. 跨进程、跨语言
```

### 架构图

```
┌─────────────────────────────────────────────────────────────┐
│                         MCP 协议                             │
└─────────────────────────────────────────────────────────────┘

应用代码："我需要调用 get_weather 工具"
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 1：MCP Client 发送请求                                  │
│ POST http://localhost:3000/mcp                               │
│ {                                                            │
│   "jsonrpc": "2.0",                                          │
│   "method": "tools/call",                                    │
│   "params": {                                                │
│     "name": "get_weather",                                   │
│     "arguments": {"city": "北京"}                            │
│   }                                                          │
│ }                                                            │
└─────────────────────────────────────────────────────────────┘
  ↓ (HTTP/网络)
┌─────────────────────────────────────────────────────────────┐
│ 步骤 2：MCP Server 接收请求                                  │
│ - 解析 JSON-RPC 请求                                         │
│ - 找到 get_weather 工具                                      │
│ - 执行工具                                                   │
└─────────────────────────────────────────────────────────────┘
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 3：执行实际工具                                         │
│ function getWeather(city) {                                  │
│   // 调用天气 API                                            │
│   return "晴天，25°C";                                       │
│ }                                                            │
└─────────────────────────────────────────────────────────────┘
  ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 4：MCP Server 返回结果                                  │
│ {                                                            │
│   "jsonrpc": "2.0",                                          │
│   "result": {                                                │
│     "content": [                                             │
│       {"type": "text", "text": "晴天，25°C"}                 │
│     ]                                                        │
│   }                                                          │
│ }                                                            │
└─────────────────────────────────────────────────────────────┘
  ↓ (HTTP/网络)
┌─────────────────────────────────────────────────────────────┐
│ 步骤 5：MCP Client 接收结果                                  │
│ String result = "晴天，25°C";                                │
└─────────────────────────────────────────────────────────────┘
```

### 关键特点

| 特点 | 说明 |
|------|------|
| **范围** | 应用代码 ↔ 工具服务器 |
| **职责** | 如何管理和调用远程工具 |
| **工具位置** | 在独立的 MCP Server 中 |
| **工具发现** | 支持动态发现（tools/list） |
| **标准化** | Anthropic 定义的标准协议 |
| **跨进程** | 是（通过 HTTP/stdio） |

## 核心区别对比

| 维度 | Function Calling | MCP |
|------|-----------------|-----|
| **定义者** | OpenAI (2023-06) | Anthropic (2024) |
| **协议层级** | 应用层（LLM ↔ 应用） | 传输层（应用 ↔ 工具服务器） |
| **解决问题** | LLM 如何请求调用工具 | 工具如何跨进程调用 |
| **通信方** | LLM ↔ 应用代码 | 应用代码 ↔ 工具服务器 |
| **协议格式** | 各模型不同（OpenAI、Claude 等） | 统一的 JSON-RPC 2.0 |
| **工具位置** | 应用代码中 | 独立的 MCP Server |
| **工具发现** | 每次请求传递 | 动态发现（tools/list） |
| **跨进程** | 否 | 是 |
| **跨语言** | 否 | 是 |
| **标准化** | 行业标准（多种实现） | Anthropic 标准 |

## 它们的关系

### 1. 不同层级

```
┌─────────────────────────────────────┐
│         用户                         │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│         LLM (GPT-4/Claude)          │
│                                     │
│    ← Function Calling 协议 →        │  (应用层)
│                                     │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│         应用代码                      │
│    (Java/Python/Node.js)            │
│                                     │
│    ← MCP 协议 →                     │  (传输层)
│                                     │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│         MCP Server                   │
│    (工具服务器)                      │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│         实际工具                      │
│    (天气API、数据库等)               │
└─────────────────────────────────────┘
```

### 2. 可以独立使用

#### 只使用 Function Calling（不用 MCP）

```
用户 → LLM (Function Calling) → 应用代码 → 工具（在应用中）
```

**示例：**
```java
@Component
public class WeatherTool {
    @Tool
    public String getWeather(String city) {
        // 直接在应用代码中实现
        return callWeatherAPI(city);
    }
}

@Service
public class AgentService {
    public String chat(String message) {
        // LLM 通过 Function Calling 调用工具
        return chatClient.prompt()
            .user(message)
            .functions(weatherTool)  // 工具在应用中
            .call()
            .content();
    }
}
```

**适用场景：**
- ✅ 工具都在同一个应用中
- ✅ 不需要跨语言
- ✅ 不需要多应用共享工具

#### 只使用 MCP（不用 Function Calling）

```
应用代码 → MCP Client → MCP Server → 工具
```

**示例：**
```java
@Service
public class DataService {
    private final McpClient mcpClient;

    public String getData(String query) {
        // 直接调用 MCP Server，不经过 LLM
        return mcpClient.callTool("query_database",
            Map.of("query", query));
    }
}
```

**适用场景：**
- ✅ 不需要 LLM 决策
- ✅ 只是需要调用远程工具
- ✅ 工具在不同语言/进程中

### 3. 组合使用（最强大）

```
用户 → LLM (Function Calling) → 应用代码 → MCP Client → MCP Server → 工具
```

**完整流程：**

```
用户："北京天气怎么样？"
  ↓
┌─────────────────────────────────────┐
│ LLM (Function Calling)              │
│ "我需要调用 get_weather 工具"       │
└─────────────────────────────────────┘
  ↓
┌─────────────────────────────────────┐
│ 应用代码                             │
│ "收到 LLM 的工具调用请求"            │
└─────────────────────────────────────┘
  ↓
┌─────────────────────────────────────┐
│ MCP Client                          │
│ "通过 MCP 协议调用远程工具"          │
└─────────────────────────────────────┘
  ↓ (HTTP/网络)
┌─────────────────────────────────────┐
│ MCP Server (Python)                 │
│ "执行 Python 实现的天气工具"         │
└─────────────────────────────────────┘
  ↓
返回结果 → MCP Client → 应用代码 → LLM → 用户
```

**代码示例：**

```java
// 1. 定义 MCP 工具包装器
@Component
public class McpWeatherTool {
    private final McpClient mcpClient;

    @Tool(description = "查询天气")
    public String getWeather(String city) {
        // 通过 MCP 调用远程工具
        return mcpClient.callTool("get_weather",
            Map.of("city", city));
    }
}

// 2. Agent 使用工具
@Service
public class AgentService {
    private final ChatClient chatClient;
    private final McpWeatherTool mcpWeatherTool;

    public String chat(String message) {
        // LLM 通过 Function Calling 调用工具
        // 工具内部通过 MCP 调用远程服务
        return chatClient.prompt()
            .user(message)
            .functions(mcpWeatherTool)
            .call()
            .content();
    }
}
```

**适用场景：**
- ✅ 需要 LLM 智能决策
- ✅ 工具在不同语言/进程中
- ✅ 需要跨语言集成（Java + Python）

## 实际场景对比

### 场景 1：简单应用（只用 Function Calling）

**需求：** Java 应用，工具都在 Java 中实现

```
用户 → LLM → Java 应用 → Java 工具
```

**实现：**
```java
@Component
public class Tools {
    @Tool
    public String getWeather(String city) { ... }

    @Tool
    public double calculate(String expr) { ... }
}

// 只需要 Function Calling
chatClient.prompt()
    .user(message)
    .functions(tools)
    .call()
    .content();
```

**不需要 MCP！**

### 场景 2：跨语言集成（Function Calling + MCP）

**需求：** Java 应用，但需要调用 Python 实现的 ML 工具

```
用户 → LLM → Java 应用 → MCP Client → Python MCP Server → Python ML 工具
```

**实现：**

**Java 应用：**
```java
@Component
public class MlTool {
    private final McpClient mcpClient;

    @Tool(description = "机器学习预测")
    public String predict(String data) {
        // 通过 MCP 调用 Python 工具
        return mcpClient.callTool("ml_predict",
            Map.of("data", data));
    }
}

// Function Calling + MCP
chatClient.prompt()
    .user(message)
    .functions(mlTool)  // Function Calling
    .call()
    .content();
```

**Python MCP Server：**
```python
# mcp_server.py
@app.route('/mcp', methods=['POST'])
def handle_mcp():
    if method == 'tools/call':
        if tool_name == 'ml_predict':
            # 使用 TensorFlow/PyTorch
            result = model.predict(data)
            return result
```

**需要 Function Calling + MCP！**

### 场景 3：Claude Desktop 集成（只用 MCP）

**需求：** 让 Claude Desktop 使用你的工具

```
Claude Desktop → MCP Client (内置) → 你的 MCP Server → 你的工具
```

**实现：**

**你的 MCP Server：**
```java
@RestController
@RequestMapping("/mcp")
public class McpServer {
    @PostMapping
    public Map<String, Object> handle(@RequestBody Map<String, Object> request) {
        String method = (String) request.get("method");

        if ("tools/list".equals(method)) {
            return listTools();
        } else if ("tools/call".equals(method)) {
            return callTool(request);
        }
    }
}
```

**Claude Desktop 配置：**
```json
{
  "mcpServers": {
    "my-tools": {
      "url": "http://localhost:8080/mcp"
    }
  }
}
```

**只需要 MCP！** (Claude Desktop 内置了 Function Calling)

## 总结

### Function Calling

**是什么：** LLM 与应用之间的协议
**解决：** LLM 如何请求调用工具
**范围：** LLM ↔ 应用代码
**类比：** HTTP（应用层协议）

### MCP

**是什么：** 工具服务器与客户端之间的协议
**解决：** 工具如何跨进程调用
**范围：** 应用代码 ↔ 工具服务器
**类比：** gRPC/REST API（服务间通信）

### 关系

```
Function Calling 和 MCP 是不同层级的协议：
- Function Calling 在上层（LLM ↔ 应用）
- MCP 在下层（应用 ↔ 工具服务器）
- 可以独立使用
- 可以组合使用（最强大）
```

### 选择指南

| 场景 | 使用方案 |
|------|---------|
| 工具都在同一应用中 | 只用 Function Calling |
| 需要跨语言集成 | Function Calling + MCP |
| 为 Claude Desktop 提供工具 | 只用 MCP |
| 多应用共享工具 | Function Calling + MCP |
| 简单的工具调用（不需要 LLM） | 只用 MCP |

### 类比总结

```
Function Calling : MCP
    =
HTTP : gRPC
    =
应用层协议 : 传输层协议
    =
LLM如何请求 : 工具如何调用
```

**它们解决不同层级的问题，可以组合使用！**
