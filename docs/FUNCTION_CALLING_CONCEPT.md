# Function Calling：概念、历史与实现

## 核心理解

**Function Calling 不是一个具体的技术实现，而是一个概念/协议/规范。**

类比：
- **REST API** 是一个概念，不同公司有不同实现
- **OAuth 2.0** 是一个协议，不同平台有不同实现
- **Function Calling** 是一个规范，不同模型有不同实现

## 历史：谁定义的？

### 2023年6月：OpenAI 首次提出

OpenAI 在 GPT-3.5-turbo 和 GPT-4 中首次引入 Function Calling 功能。

**官方博客：**
> "Function calling allows developers to describe functions to GPT models and have the model intelligently choose to output a JSON object containing arguments to call those functions."

**为什么 OpenAI 要创造这个概念？**

在 Function Calling 之前，开发者只能通过 Prompt Engineering 让模型"假装"调用工具：

```
❌ 旧方式（Prompt Engineering）：

System: 你是一个助手。如果用户问天气，请回复：
{"action": "get_weather", "city": "xxx"}

User: 北京天气怎么样？
Assistant: {"action": "get_weather", "city": "北京"}

问题：
1. 不可靠：模型可能不按格式返回
2. 浪费 Token：需要很长的 System Prompt
3. 难以解析：返回的格式不标准
```

```
✅ 新方式（Function Calling）：

API 请求中直接定义工具：
{
  "tools": [{
    "type": "function",
    "function": {
      "name": "get_weather",
      "description": "查询天气",
      "parameters": {...}
    }
  }]
}

模型返回标准格式：
{
  "tool_calls": [{
    "id": "call_123",
    "function": {
      "name": "get_weather",
      "arguments": "{\"city\": \"北京\"}"
    }
  }]
}

优势：
1. 可靠：模型经过专门训练
2. 标准：固定的 JSON 格式
3. 高效：不需要长 Prompt
```

### 2023年下半年：行业跟进

其他模型提供商纷纷实现类似功能：

| 时间 | 提供商 | 功能名称 |
|------|--------|---------|
| 2023-06 | OpenAI | Function Calling |
| 2023-08 | Anthropic (Claude) | Tool Use |
| 2023-10 | Google (Gemini) | Function Calling |
| 2023-11 | 通义千问 | Function Call |
| 2023-12 | 文心一言 | 函数调用 |

### 2024年：成为行业标准

Function Calling 成为 LLM 的标准能力，就像 REST API 成为 Web 服务的标准一样。

## Function Calling 是一个概念，包含多个步骤

### 概念定义

**Function Calling 是一个端到端的协议，定义了 LLM 如何与外部工具交互。**

包含以下步骤：

```
┌─────────────────────────────────────────────────────────────┐
│              Function Calling 完整流程                       │
└─────────────────────────────────────────────────────────────┘

步骤 1：工具定义（Tool Definition）
    ↓
    开发者定义工具的 JSON Schema
    - 工具名称
    - 工具描述
    - 参数定义

步骤 2：工具注册（Tool Registration）
    ↓
    把工具定义发送给 LLM
    - 通过 API 请求的 tools 字段

步骤 3：意图识别（Intent Recognition）
    ↓
    LLM 分析用户输入，决定是否需要调用工具
    - 这是 LLM 内部的推理过程

步骤 4：工具调用请求（Tool Call Request）
    ↓
    LLM 返回工具调用请求
    - 标准的 JSON 格式
    - 包含工具名称和参数

步骤 5：工具执行（Tool Execution）
    ↓
    开发者的代码执行工具
    - 调用实际的函数/API
    - 获取结果

步骤 6：结果返回（Result Return）
    ↓
    把工具执行结果返回给 LLM
    - 通过特殊的消息格式

步骤 7：最终响应（Final Response）
    ↓
    LLM 基于工具结果生成最终回复
    - 自然语言回复给用户
```

**每个步骤都有标准的格式和协议！**

## 不同模型的实现差异

虽然概念相同，但每个模型提供商的实现细节不同。

### OpenAI 的实现

**工具定义格式：**
```json
{
  "model": "gpt-4",
  "messages": [...],
  "tools": [
    {
      "type": "function",
      "function": {
        "name": "get_weather",
        "description": "查询天气",
        "parameters": {
          "type": "object",
          "properties": {
            "city": {
              "type": "string",
              "description": "城市名称"
            }
          },
          "required": ["city"]
        }
      }
    }
  ]
}
```

**工具调用返回格式：**
```json
{
  "choices": [{
    "message": {
      "role": "assistant",
      "content": null,
      "tool_calls": [
        {
          "id": "call_abc123",
          "type": "function",
          "function": {
            "name": "get_weather",
            "arguments": "{\"city\": \"北京\"}"
          }
        }
      ]
    },
    "finish_reason": "tool_calls"
  }]
}
```

**工具结果格式：**
```json
{
  "role": "tool",
  "tool_call_id": "call_abc123",
  "content": "{\"temperature\": 25, \"condition\": \"晴天\"}"
}
```

### Anthropic (Claude) 的实现

**工具定义格式：**
```json
{
  "model": "claude-3-opus",
  "messages": [...],
  "tools": [
    {
      "name": "get_weather",
      "description": "查询天气",
      "input_schema": {
        "type": "object",
        "properties": {
          "city": {
            "type": "string",
            "description": "城市名称"
          }
        },
        "required": ["city"]
      }
    }
  ]
}
```

**注意差异：**
- OpenAI 用 `parameters`
- Claude 用 `input_schema`
- OpenAI 有 `type: "function"` 包装
- Claude 直接定义

**工具调用返回格式：**
```json
{
  "content": [
    {
      "type": "tool_use",
      "id": "toolu_123",
      "name": "get_weather",
      "input": {
        "city": "北京"
      }
    }
  ],
  "stop_reason": "tool_use"
}
```

**注意差异：**
- OpenAI 用 `tool_calls` 数组
- Claude 用 `content` 数组，类型为 `tool_use`
- OpenAI 的参数是 JSON 字符串
- Claude 的参数是 JSON 对象

**工具结果格式：**
```json
{
  "role": "user",
  "content": [
    {
      "type": "tool_result",
      "tool_use_id": "toolu_123",
      "content": "{\"temperature\": 25, \"condition\": \"晴天\"}"
    }
  ]
}
```

### 通义千问的实现

**工具定义格式：**
```json
{
  "model": "qwen-max",
  "input": {
    "messages": [...]
  },
  "parameters": {
    "tools": [
      {
        "type": "function",
        "function": {
          "name": "get_weather",
          "description": "查询天气",
          "parameters": {
            "type": "object",
            "properties": {
              "city": {
                "type": "string",
                "description": "城市名称"
              }
            },
            "required": ["city"]
          }
        }
      }
    ]
  }
}
```

**注意差异：**
- 工具定义在 `parameters.tools` 下
- 消息在 `input.messages` 下
- 格式类似 OpenAI，但嵌套层级不同

## 对比表

| 特性 | OpenAI | Claude | 通义千问 |
|------|--------|--------|---------|
| **工具定义字段** | `parameters` | `input_schema` | `parameters` |
| **工具包装** | `type: "function"` | 无 | `type: "function"` |
| **工具调用字段** | `tool_calls` | `content[type=tool_use]` | `tool_calls` |
| **参数格式** | JSON 字符串 | JSON 对象 | JSON 字符串 |
| **工具结果角色** | `role: "tool"` | `role: "user"` | `role: "tool"` |
| **结束原因** | `finish_reason: "tool_calls"` | `stop_reason: "tool_use"` | `finish_reason: "tool_calls"` |

## 为什么需要框架？

### 问题：手动适配每个模型太麻烦

```java
// 手动实现：需要为每个模型写适配代码
public String chat(String message, String model) {
    if (model.equals("gpt-4")) {
        // OpenAI 格式
        Map<String, Object> request = new HashMap<>();
        request.put("tools", convertToOpenAIFormat(tools));
        // ...
    } else if (model.equals("claude-3")) {
        // Claude 格式
        Map<String, Object> request = new HashMap<>();
        request.put("tools", convertToClaudeFormat(tools));
        // ...
    } else if (model.equals("qwen-max")) {
        // 通义千问格式
        Map<String, Object> request = new HashMap<>();
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("tools", convertToQwenFormat(tools));
        request.put("parameters", parameters);
        // ...
    }

    // 解析响应也需要不同的逻辑
    if (model.equals("gpt-4")) {
        return parseOpenAIResponse(response);
    } else if (model.equals("claude-3")) {
        return parseClaudeResponse(response);
    } else if (model.equals("qwen-max")) {
        return parseQwenResponse(response);
    }
}

// 每个模型都需要：
// 1. convertToXXXFormat() - 转换工具定义格式
// 2. parseXXXResponse() - 解析响应格式
// 3. buildXXXToolResult() - 构建工具结果格式

// 总计：每个模型约 200 行适配代码
// 支持 5 个模型 = 1000 行代码！
```

### 解决方案：框架统一接口

```java
// Spring AI：统一接口
@Service
public class AgentService {
    private final ChatClient chatClient;

    public String chat(String message) {
        // 同样的代码，支持所有模型！
        return chatClient.prompt()
            .user(message)
            .functions(weatherTool)
            .call()
            .content();
    }
}

// 切换模型只需要改配置：
spring:
  ai:
    openai:  # 或 anthropic, qwen, etc.
      api-key: xxx
```

**Spring AI 内部处理：**
```java
// Spring AI 的 ModelAdapter 接口
public interface ChatModel {
    ChatResponse call(Prompt prompt);
}

// OpenAI 适配器
public class OpenAiChatModel implements ChatModel {
    public ChatResponse call(Prompt prompt) {
        // 转换为 OpenAI 格式
        // 调用 OpenAI API
        // 解析 OpenAI 响应
        // 转换为统一的 ChatResponse
    }
}

// Claude 适配器
public class AnthropicChatModel implements ChatModel {
    public ChatResponse call(Prompt prompt) {
        // 转换为 Claude 格式
        // 调用 Claude API
        // 解析 Claude 响应
        // 转换为统一的 ChatResponse
    }
}

// 你的代码只需要使用统一的接口！
```

## Function Calling 的本质

### 它是一个协议栈

类比 HTTP 协议栈：

```
┌─────────────────────────────────────┐
│      应用层（你的代码）              │
│  chatClient.call(message, tools)    │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│      框架层（Spring AI）             │
│  - 统一接口                          │
│  - 模型适配                          │
│  - 工具管理                          │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│      协议层（Function Calling）      │
│  - 工具定义格式                      │
│  - 工具调用格式                      │
│  - 工具结果格式                      │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│      传输层（HTTP/HTTPS）            │
│  - API 请求                          │
│  - API 响应                          │
└─────────────────────────────────────┘
              ↓
┌─────────────────────────────────────┐
│      模型层（LLM）                   │
│  - OpenAI GPT-4                     │
│  - Anthropic Claude                 │
│  - 通义千问                          │
└─────────────────────────────────────┘
```

### 它是一个概念，不是具体实现

**类比：**

| 概念 | 具体实现 |
|------|---------|
| **REST API** | Spring REST, Express.js, Django REST |
| **OAuth 2.0** | Google OAuth, GitHub OAuth, 微信登录 |
| **SQL** | MySQL, PostgreSQL, Oracle |
| **Function Calling** | OpenAI Function Calling, Claude Tool Use, 通义千问 Function Call |

**Function Calling 定义了"做什么"，不是"怎么做"：**
- ✅ 定义了工具如何描述（JSON Schema）
- ✅ 定义了工具如何调用（请求/响应格式）
- ✅ 定义了结果如何返回（消息格式）
- ❌ 没有定义 LLM 内部如何决策（每个模型不同）
- ❌ 没有定义具体的 API 端点（每个提供商不同）
- ❌ 没有定义具体的实现细节（每个提供商不同）

## 总结

### Function Calling 是什么？

1. **概念/协议**：定义了 LLM 与外部工具交互的标准方式
2. **行业标准**：由 OpenAI 提出，现在是 LLM 的标准能力
3. **端到端流程**：包含工具定义、调用、执行、返回等多个步骤

### 不是什么？

1. ❌ 不是具体的 API
2. ❌ 不是某个公司的专利技术
3. ❌ 不是单一的动作

### 为什么需要框架？

因为：
1. 每个模型的实现细节不同
2. 手动适配需要大量代码
3. 框架提供统一接口，自动处理差异

### 类比理解

```
Function Calling 就像 "REST API"：
- REST API 是一个概念，定义了如何设计 Web API
- 不同公司有不同实现（Spring REST, Express.js）
- 但都遵循相同的原则（HTTP 方法、状态码、资源路径）

Function Calling 也是一个概念，定义了如何让 LLM 调用工具：
- 不同模型有不同实现（OpenAI, Claude, 通义千问）
- 但都遵循相同的原则（工具定义、工具调用、结果返回）
```

### 你的理解完全正确！

> "它不是一个具体的动作，而是一个概念统称，包含多个动作的实现"

✅ 完全正确！Function Calling 是一个协议/规范，定义了一套标准流程，不同的模型提供商有不同的具体实现。
