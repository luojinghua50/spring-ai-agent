# MCP 协议的正确实现架构

## 核心理解

**MCP 是跨进程/跨服务的通信协议，不是同一进程内的调用！**

类比：
- ❌ 同进程 MCP = 自己调用自己的 REST API（没有意义）
- ✅ 跨进程 MCP = 调用其他服务的 REST API（有意义）

## 错误架构（当前实现）

```
┌─────────────────────────────────────┐
│  同一个 Spring Boot 应用 (Port 8080) │
│                                     │
│  Agent → McpClient → McpServer      │
│           (内存调用)   (内存调用)    │
│                         ↓           │
│                       Tools         │
└─────────────────────────────────────┘

问题：McpClient 和 McpServer 在同一个 JVM 进程中
     为什么不直接调用 Tools？
```

## 正确架构

### 架构 1：Java + 独立 MCP Server（推荐）

```
┌─────────────────────┐         ┌─────────────────────┐
│  Java Application   │         │  MCP Server         │
│  Port: 8080         │  HTTP   │  Port: 3000         │
│  Process ID: 1234   │  (网络) │  Process ID: 5678   │
│                     │         │                     │
│  Agent              │         │  HTTP Server        │
│    ↓                │         │    ↓                │
│  McpClient ─────────┼────────→│  MCP Protocol       │
│    (WebClient)      │         │    ↓                │
│                     │         │  Tools              │
│                     │         │  - Python ML Tool   │
│                     │         │  - Data Tool        │
└─────────────────────┘         └─────────────────────┘
  你的业务应用                     独立的工具服务
  (Spring Boot)                  (Python/Node.js/Go)
```

**为什么这样做？**
- ✅ Java 擅长业务逻辑，Python 擅长 ML/数据分析
- ✅ 工具服务可以独立部署、扩展、重启
- ✅ 多个应用可以共享同一个工具服务
- ✅ 工具崩溃不会影响主应用

### 架构 2：只有 MCP Server（暴露给外部）

```
┌─────────────────────┐         ┌─────────────────────┐
│  Claude Desktop     │         │  Your Spring Boot   │
│  (官方应用)          │  HTTP   │  Port: 8080         │
│                     │         │                     │
│  内置 MCP Client    │────────→│  MCP Server         │
│                     │         │    ↓                │
│                     │         │  Tools              │
│                     │         │  - Database Tool    │
│                     │         │  - File Tool        │
└─────────────────────┘         └─────────────────────┘

或者：

┌─────────────────────┐
│  External System    │
│  (任何支持 MCP 的)   │
│                     │
│  MCP Client ────────┼───┐
└─────────────────────┘   │
                          │
┌─────────────────────┐   │
│  Another App        │   │     ┌─────────────────────┐
│                     │   │     │  Your Spring Boot   │
│  MCP Client ────────┼───┼────→│  Port: 8080         │
└─────────────────────┘   │     │                     │
                          │     │  MCP Server         │
┌─────────────────────┐   │     │  (只有 Server)      │
│  Third App          │   │     │    ↓                │
│                     │   │     │  Tools              │
│  MCP Client ────────┼───┘     └─────────────────────┘
└─────────────────────┘
```

**为什么这样做？**
- ✅ 你的工具可以被任何支持 MCP 的系统使用
- ✅ Claude Desktop 可以直接使用你的工具
- ✅ 集中管理工具的权限和配置

### 架构 3：混合架构

```
┌─────────────────────┐         ┌─────────────────────┐
│  Your Java App      │         │  Python MCP Server  │
│  Port: 8080         │  HTTP   │  Port: 3000         │
│                     │         │                     │
│  Agent              │         │  MCP Server         │
│    ↓                │         │    ↓                │
│  McpClient ─────────┼────────→│  ML Tools           │
│                     │         │  - TensorFlow       │
│                     │         │  - PyTorch          │
└─────────────────────┘         └─────────────────────┘
         │
         │ 同时暴露
         ↓
┌─────────────────────┐
│  MCP Server         │
│  (内置在 Java App)   │
│    ↓                │
│  Java Tools         │
│  - Database         │
│  - Business Logic   │
└─────────────────────┘
         ↑
         │ HTTP
┌─────────────────────┐
│  Claude Desktop     │
│  内置 MCP Client    │
└─────────────────────┘
```

**为什么这样做？**
- ✅ 调用 Python 工具（跨语言）
- ✅ 暴露 Java 工具给外部使用
- ✅ 最大的灵活性

## 代码实现示例

### 示例 1：Java App (只有 Client)

```java
// 只保留 McpClient，删除 McpServer
@Configuration
public class McpConfig {

    @Bean
    public McpClient mcpClient() {
        // 连接到外部 MCP Server
        return new McpClient("http://localhost:3000/mcp");
    }

    // ❌ 删除 McpServer
    // @Bean
    // public McpServer mcpServer() { ... }
}

@Service
public class AgentService {
    private final McpClient mcpClient;

    public String chat(String message) {
        // 通过 MCP Client 调用远程工具
        String result = mcpClient.callTool("get_weather", args);
        return result;
    }
}
```

**外部 MCP Server (Python)：**

```python
# external_mcp_server.py
from flask import Flask, request, jsonify

app = Flask(__name__)

@app.route('/mcp', methods=['POST'])
def handle_mcp():
    req = request.json
    method = req['method']

    if method == 'tools/list':
        return jsonify({
            "jsonrpc": "2.0",
            "id": req['id'],
            "result": {
                "tools": [
                    {
                        "name": "ml_predict",
                        "description": "使用机器学习模型预测",
                        "inputSchema": {...}
                    }
                ]
            }
        })

    elif method == 'tools/call':
        tool_name = req['params']['name']
        arguments = req['params']['arguments']

        # 执行 Python 工具
        result = execute_ml_model(arguments)

        return jsonify({
            "jsonrpc": "2.0",
            "id": req['id'],
            "result": {"content": [{"type": "text", "text": result}]}
        })

if __name__ == '__main__':
    app.run(port=3000)
```

**启动方式：**
```bash
# Terminal 1: 启动 Python MCP Server
python external_mcp_server.py

# Terminal 2: 启动 Java Application
mvn spring-boot:run
```

### 示例 2：Java App (只有 Server)

```java
// 只保留 McpServer，删除 McpClient
@Configuration
public class McpConfig {

    @Bean
    public McpServer mcpServer(ToolRepository toolRepository) {
        return new McpServer(toolRepository);
    }

    // ❌ 删除 McpClient
    // @Bean
    // public McpClient mcpClient() { ... }
}

@RestController
@RequestMapping("/mcp")
public class McpServerController {
    private final ToolRepository toolRepository;

    @PostMapping
    public Map<String, Object> handleMcp(@RequestBody Map<String, Object> request) {
        String method = (String) request.get("method");

        if ("tools/list".equals(method)) {
            // 返回工具列表
            return listTools();
        } else if ("tools/call".equals(method)) {
            // 执行工具
            return callTool(request);
        }

        return errorResponse("Unknown method");
    }
}
```

**外部使用（Claude Desktop 配置）：**

```json
// claude_desktop_config.json
{
  "mcpServers": {
    "my-java-tools": {
      "url": "http://localhost:8080/mcp"
    }
  }
}
```

### 示例 3：Agent 直接调用 Tools（最简单）

```java
// 不使用 MCP，直接调用
@Configuration
public class ToolConfig {

    @Bean
    public List<Tool> tools() {
        List<Tool> tools = new ArrayList<>();
        tools.add(new CalculatorTool());
        tools.add(new WeatherTool());
        return tools;
    }
}

@Service
public class AgentService {
    private final List<Tool> tools;

    public String chat(String message) {
        // 直接使用工具，不经过 MCP
        for (Tool tool : tools) {
            if (shouldUseTool(tool, message)) {
                return tool.execute(args);
            }
        }
    }
}
```

## 如何选择架构？

### 选择"只有 Client"（调用外部 MCP Server）

**适用场景：**
- ✅ 需要使用 Python/Node.js 实现的工具
- ✅ 需要使用第三方提供的 MCP Server
- ✅ 工具需要特殊的运行环境

**示例：**
- Java 应用需要调用 Python ML 模型
- 使用 Anthropic 官方提供的 MCP Server
- 调用需要 GPU 的工具服务器

### 选择"只有 Server"（暴露工具给外部）

**适用场景：**
- ✅ 你的工具需要被 Claude Desktop 使用
- ✅ 你的工具需要被多个应用使用
- ✅ 你想提供标准化的工具服务

**示例：**
- 提供数据库查询工具给 Claude Desktop
- 多个 AI 应用共享你的业务工具
- 对外提供 MCP 工具服务

### 选择"直接调用"（不使用 MCP）

**适用场景：**
- ✅ 所有工具都在同一个 Java 应用中
- ✅ 不需要跨语言集成
- ✅ 不需要对外暴露工具

**示例：**
- 简单的单体应用
- 内部使用的 Agent 系统
- 快速原型开发

## 总结

| 架构 | McpClient | McpServer | 适用场景 |
|------|-----------|-----------|---------|
| 只有 Client | ✅ | ❌ | 调用外部工具（Python/Node.js） |
| 只有 Server | ❌ | ✅ | 暴露工具给外部（Claude Desktop） |
| 混合架构 | ✅ | ✅ | 既调用外部，又暴露给外部 |
| 直接调用 | ❌ | ❌ | 单体应用，最简单 |
| **同进程** | ✅ | ✅ | **❌ 没有意义！** |

## 推荐方案

**对于你的项目：**

1. **如果只是学习 MCP 协议**：
   - 实现一个独立的 Python/Node.js MCP Server
   - Java 应用只保留 McpClient
   - 体验真正的跨进程通信

2. **如果是生产环境**：
   - 评估是否真的需要 MCP
   - 如果不需要跨语言/跨服务，直接调用 Tools
   - 如果需要，选择"只有 Client"或"只有 Server"

3. **如果想要最大灵活性**：
   - 使用混合架构
   - 但要清楚每个组件的职责
