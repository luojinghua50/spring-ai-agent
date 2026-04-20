# Function Calling 完全指南

## 什么是 Function Calling？

**Function Calling（函数调用/工具调用）是让 LLM 能够调用外部工具/函数的能力。**

### 核心概念

```
用户问题 → LLM 分析 → 决定调用工具 → 执行工具 → LLM 生成回复
```

## 为什么需要 Function Calling？

### LLM 的局限性

```
用户：北京今天天气怎么样？
LLM：❌ 我不知道实时天气，我的知识截止到 2023 年...

用户：帮我计算 123456 * 789012
LLM：❌ 约等于 97,000,000（错误！正确答案是 97,408,627,872）

用户：查询订单 #12345 的状态
LLM：❌ 我无法访问你的数据库...

用户：给 john@example.com 发封邮件
LLM：❌ 我无法发送邮件...
```

### Function Calling 解决的问题

| 问题 | 传统 LLM | Function Calling |
|------|---------|------------------|
| 实时数据 | ❌ 不知道 | ✅ 调用 API 获取 |
| 精确计算 | ❌ 容易出错 | ✅ 调用计算器 |
| 私有数据 | ❌ 无法访问 | ✅ 查询数据库 |
| 执行操作 | ❌ 无法执行 | ✅ 调用函数执行 |

## 工作原理

### 完整流程示例

**场景：用户问"北京今天天气怎么样？"**

#### 步骤 1：定义工具

```json
{
  "name": "get_weather",
  "description": "查询指定城市的实时天气信息",
  "parameters": {
    "type": "object",
    "properties": {
      "city": {
        "type": "string",
        "description": "城市名称，例如：北京、上海"
      }
    },
    "required": ["city"]
  }
}
```

#### 步骤 2：发送请求给 LLM

```json
{
  "model": "gpt-4",
  "messages": [
    {
      "role": "user",
      "content": "北京今天天气怎么样？"
    }
  ],
  "tools": [
    {
      "type": "function",
      "function": {
        "name": "get_weather",
        "description": "查询指定城市的实时天气信息",
        "parameters": {...}
      }
    }
  ]
}
```

#### 步骤 3：LLM 分析并返回工具调用

```json
{
  "choices": [
    {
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
    }
  ]
}
```

**LLM 的思考过程：**
```
用户问北京天气 → 我需要实时数据 → 我有 get_weather 工具 → 调用它！
```

#### 步骤 4：执行工具

```java
// 系统解析工具调用
String toolName = "get_weather";
String arguments = "{\"city\": \"北京\"}";

// 执行工具
String result = weatherTool.execute(arguments);
// 返回："{\"city\": \"北京\", \"temperature\": 25, \"condition\": \"晴天\"}"
```

#### 步骤 5：把工具结果返回给 LLM

```json
{
  "model": "gpt-4",
  "messages": [
    {
      "role": "user",
      "content": "北京今天天气怎么样？"
    },
    {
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
    {
      "role": "tool",
      "tool_call_id": "call_abc123",
      "content": "{\"city\": \"北京\", \"temperature\": 25, \"condition\": \"晴天\"}"
    }
  ]
}
```

#### 步骤 6：LLM 生成最终回复

```json
{
  "choices": [
    {
      "message": {
        "role": "assistant",
        "content": "北京今天是晴天，温度 25°C。"
      },
      "finish_reason": "stop"
    }
  ]
}
```

### 流程图

```
┌─────────────────────────────────────────────────────────────┐
│                     Function Calling 流程                    │
└─────────────────────────────────────────────────────────────┘

用户输入："北京今天天气怎么样？"
    ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 1：发送请求给 LLM                                       │
│ - 用户消息                                                   │
│ - 可用工具列表（JSON Schema）                                │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 2：LLM 分析                                             │
│ "用户问天气 → 需要实时数据 → 调用 get_weather 工具"          │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 3：LLM 返回工具调用请求                                 │
│ {                                                            │
│   "tool_calls": [{                                           │
│     "function": {                                            │
│       "name": "get_weather",                                 │
│       "arguments": "{\"city\": \"北京\"}"                    │
│     }                                                        │
│   }]                                                         │
│ }                                                            │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 4：系统执行工具                                         │
│ weatherTool.execute({"city": "北京"})                        │
│ → 调用天气 API                                               │
│ → 返回：{"temperature": 25, "condition": "晴天"}             │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 5：把工具结果返回给 LLM                                 │
│ - 原始用户消息                                               │
│ - LLM 的工具调用                                             │
│ - 工具执行结果                                               │
└─────────────────────────────────────────────────────────────┘
    ↓
┌─────────────────────────────────────────────────────────────┐
│ 步骤 6：LLM 生成最终回复                                     │
│ "北京今天是晴天，温度 25°C。"                                │
└─────────────────────────────────────────────────────────────┘
    ↓
返回给用户
```

## 实现方式对比

### 方式 1：手动实现（完全控制）

```java
public class ManualFunctionCalling {

    public String chat(String userMessage) {
        // 1. 定义工具
        List<Tool> tools = Arrays.asList(
            new Tool("get_weather", "查询天气", buildWeatherSchema()),
            new Tool("calculator", "计算器", buildCalculatorSchema())
        );

        // 2. 构建请求
        Map<String, Object> request = new HashMap<>();
        request.put("model", "gpt-4");
        request.put("messages", List.of(
            Map.of("role", "user", "content", userMessage)
        ));
        request.put("tools", convertToolsToSchema(tools));

        // 3. 调用 LLM
        String response = callLLM(request);

        // 4. 解析响应
        Map<String, Object> responseJson = parseJson(response);
        List<ToolCall> toolCalls = extractToolCalls(responseJson);

        // 5. 如果没有工具调用，直接返回
        if (toolCalls.isEmpty()) {
            return extractContent(responseJson);
        }

        // 6. 执行工具调用
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "user", "content", userMessage));
        messages.add(Map.of(
            "role", "assistant",
            "tool_calls", toolCalls
        ));

        for (ToolCall toolCall : toolCalls) {
            // 执行工具
            String result = executeTool(toolCall.getName(), toolCall.getArguments());

            // 添加工具结果
            messages.add(Map.of(
                "role", "tool",
                "tool_call_id", toolCall.getId(),
                "content", result
            ));
        }

        // 7. 再次调用 LLM，获取最终回复
        request.put("messages", messages);
        String finalResponse = callLLM(request);

        return extractContent(parseJson(finalResponse));
    }

    private String executeTool(String name, String arguments) {
        switch (name) {
            case "get_weather":
                return weatherTool.execute(arguments);
            case "calculator":
                return calculatorTool.execute(arguments);
            default:
                throw new RuntimeException("Unknown tool: " + name);
        }
    }

    // ... 其他辅助方法（约 200 行）
}
```

**优点：**
- ✅ 完全控制流程
- ✅ 可以自定义每一步

**缺点：**
- ❌ 代码量大（300+ 行）
- ❌ 需要处理各种边界情况
- ❌ 需要手动管理消息历史

### 方式 2：使用 Spring AI（自动处理）

```java
@Component
public class WeatherTool {
    @Tool(description = "查询指定城市的实时天气信息")
    public String getWeather(@ToolParam(description = "城市名称") String city) {
        // 调用天气 API
        return callWeatherAPI(city);
    }
}

@Service
public class AgentService {
    private final ChatClient chatClient;
    private final WeatherTool weatherTool;

    public String chat(String message) {
        // Spring AI 自动处理所有步骤！
        return chatClient.prompt()
            .user(message)
            .functions(weatherTool)  // 注册工具
            .call()
            .content();
    }
}
```

**Spring AI 自动处理：**
1. ✅ 生成工具的 JSON Schema
2. ✅ 发送请求给 LLM
3. ✅ 解析工具调用
4. ✅ 执行工具方法
5. ✅ 把结果返回给 LLM
6. ✅ 返回最终回复

**优点：**
- ✅ 代码量少（20 行）
- ✅ 自动处理所有细节
- ✅ 易于维护

**缺点：**
- ⚠️ 灵活性稍低（但足够用）

### 方式 3：使用 LangChain4j（更高级）

```java
interface Assistant {
    String chat(String message);
}

@Component
public class Tools {
    @Tool("查询指定城市的实时天气信息")
    public String getWeather(String city) {
        return callWeatherAPI(city);
    }

    @Tool("计算数学表达式")
    public double calculate(String expression) {
        return eval(expression);
    }
}

@Configuration
public class AgentConfig {
    @Bean
    public Assistant assistant(ChatLanguageModel model, Tools tools) {
        return AiServices.builder(Assistant.class)
            .chatLanguageModel(model)
            .tools(tools)
            .chatMemory(MessageWindowChatMemory.withMaxMessages(10))
            .build();
    }
}
```

**LangChain4j 额外提供：**
- ✅ 自动 Memory 管理
- ✅ 内置 Agent 框架
- ✅ 更丰富的工具生态

## 多轮工具调用

### 场景：复杂问题需要多次调用工具

**用户：北京和上海今天哪个城市更暖和？**

```
第 1 轮：
用户：北京和上海今天哪个城市更暖和？
LLM：需要查询两个城市的天气
    → 调用 get_weather("北京")
    → 调用 get_weather("上海")

第 2 轮：
工具结果：
    - 北京：25°C
    - 上海：28°C
LLM：上海今天更暖和，温度 28°C，比北京高 3°C。
```

### 实现（Spring AI）

```java
@Service
public class AgentService {
    private final ChatClient chatClient;
    private final WeatherTool weatherTool;

    public String chat(String message) {
        // Spring AI 自动处理多轮调用！
        return chatClient.prompt()
            .user(message)
            .functions(weatherTool)
            .call()
            .content();
    }
}
```

**Spring AI 自动处理：**
1. LLM 决定调用 get_weather("北京")
2. 执行工具，返回结果
3. LLM 决定调用 get_weather("上海")
4. 执行工具，返回结果
5. LLM 比较两个结果，生成回复

## 工具定义的最佳实践

### 1. 清晰的描述

```java
// ❌ 不好
@Tool(description = "天气")
public String getWeather(String city) { ... }

// ✅ 好
@Tool(description = "查询指定城市的实时天气信息，包括温度、湿度、天气状况等")
public String getWeather(
    @ToolParam(description = "城市名称，例如：北京、上海、深圳") String city
) { ... }
```

### 2. 明确的参数类型

```java
// ❌ 不好
@Tool
public String search(String query) { ... }

// ✅ 好
@Tool(description = "在数据库中搜索用户")
public String searchUsers(
    @ToolParam(description = "搜索关键词") String keyword,
    @ToolParam(description = "最大返回数量，默认 10") Integer limit
) { ... }
```

### 3. 结构化的返回值

```java
// ❌ 不好
@Tool
public String getWeather(String city) {
    return "晴天，25度";  // 非结构化
}

// ✅ 好
@Tool
public String getWeather(String city) {
    WeatherData data = callWeatherAPI(city);
    return String.format(
        "城市：%s\n温度：%d°C\n湿度：%d%%\n天气：%s",
        data.getCity(),
        data.getTemperature(),
        data.getHumidity(),
        data.getCondition()
    );
}

// ✅ 更好（返回 JSON）
@Tool
public String getWeather(String city) {
    WeatherData data = callWeatherAPI(city);
    return new ObjectMapper().writeValueAsString(data);
}
```

## 常见问题

### Q1: LLM 什么时候会调用工具？

**A:** LLM 会在以下情况调用工具：
1. 需要实时数据（天气、股票、新闻）
2. 需要精确计算
3. 需要访问外部系统（数据库、API）
4. 需要执行操作（发邮件、创建订单）

**LLM 不会调用工具的情况：**
1. 问题可以用已有知识回答
2. 没有合适的工具
3. 工具描述不清晰，LLM 不知道该用

### Q2: 如果 LLM 调用了错误的工具怎么办？

**A:** 几种情况：

1. **工具描述不清晰**：
```java
// ❌ 不好：LLM 可能混淆
@Tool(description = "搜索")
public String search(String query) { ... }

// ✅ 好：明确用途
@Tool(description = "在用户数据库中搜索用户信息")
public String searchUsers(String query) { ... }

@Tool(description = "在产品数据库中搜索产品信息")
public String searchProducts(String query) { ... }
```

2. **参数错误**：
```java
@Tool
public String getWeather(String city) {
    if (city == null || city.isEmpty()) {
        return "错误：城市名称不能为空";
    }
    // ...
}
```

3. **工具执行失败**：
```java
@Tool
public String getWeather(String city) {
    try {
        return callWeatherAPI(city);
    } catch (Exception e) {
        return "错误：无法获取天气信息 - " + e.getMessage();
    }
}
```

### Q3: 可以限制工具调用次数吗？

**A:** 可以，通过 Agent 的 maxIterations 参数：

```java
// 手动实现
public String chat(String message) {
    int maxIterations = 5;  // 最多 5 轮
    int iteration = 0;

    while (iteration < maxIterations) {
        // 调用 LLM
        // 执行工具
        iteration++;
    }

    throw new RuntimeException("超过最大迭代次数");
}

// Spring AI（在 Agent 实现中设置）
@Value("${agent.max-iterations:5}")
private int maxIterations;
```

### Q4: 工具可以调用其他工具吗？

**A:** 不建议。工具应该是独立的，由 LLM 决定调用顺序。

```java
// ❌ 不好：工具调用工具
@Tool
public String complexTask(String input) {
    String weather = getWeather("北京");  // 调用另一个工具
    String calculation = calculate("1+1");  // 调用另一个工具
    return weather + calculation;
}

// ✅ 好：让 LLM 决定
@Tool
public String getWeather(String city) { ... }

@Tool
public String calculate(String expression) { ... }

// LLM 会自动决定：
// 1. 先调用 getWeather
// 2. 再调用 calculate
// 3. 组合结果
```

## 实际应用场景

### 场景 1：客服机器人

```java
@Component
public class CustomerServiceTools {

    @Tool(description = "查询订单状态")
    public String getOrderStatus(String orderId) {
        return orderService.getStatus(orderId);
    }

    @Tool(description = "取消订单")
    public String cancelOrder(String orderId) {
        return orderService.cancel(orderId);
    }

    @Tool(description = "查询物流信息")
    public String getShippingInfo(String orderId) {
        return shippingService.getInfo(orderId);
    }
}

// 用户：我的订单 #12345 什么时候到？
// LLM：调用 getOrderStatus("12345") → 已发货
//      调用 getShippingInfo("12345") → 预计明天到达
// LLM：您的订单已发货，预计明天到达。
```

### 场景 2：数据分析助手

```java
@Component
public class DataAnalysisTools {

    @Tool(description = "执行 SQL 查询")
    public String executeQuery(String sql) {
        return jdbcTemplate.queryForList(sql).toString();
    }

    @Tool(description = "生成图表")
    public String generateChart(String data, String chartType) {
        return chartService.generate(data, chartType);
    }
}

// 用户：显示上个月的销售额
// LLM：调用 executeQuery("SELECT SUM(amount) FROM sales WHERE month = '2024-03'")
//      → 结果：1,000,000
// LLM：上个月的销售额是 100 万元。
```

### 场景 3：代码助手

```java
@Component
public class CodeAssistantTools {

    @Tool(description = "搜索代码")
    public String searchCode(String keyword) {
        return codeSearchService.search(keyword);
    }

    @Tool(description = "运行测试")
    public String runTests(String testFile) {
        return testRunner.run(testFile);
    }

    @Tool(description = "查看文件内容")
    public String readFile(String filePath) {
        return fileService.read(filePath);
    }
}

// 用户：UserService 在哪个文件？
// LLM：调用 searchCode("UserService")
//      → 结果：src/main/java/com/example/UserService.java
// LLM：UserService 在 src/main/java/com/example/UserService.java 文件中。
```

## 总结

### Function Calling 的本质

**让 LLM 从"只能聊天"变成"能做事"的 AI Agent。**

### 核心流程

```
1. 定义工具（告诉 LLM 有哪些工具）
2. LLM 分析（决定是否需要调用工具）
3. 执行工具（系统执行具体操作）
4. 返回结果（LLM 生成最终回复）
```

### 实现方式选择

| 方式 | 代码量 | 灵活性 | 推荐场景 |
|------|--------|--------|---------|
| 手动实现 | 300+ 行 | 高 | 学习原理、特殊需求 |
| Spring AI | 20 行 | 中 | 大多数场景 |
| LangChain4j | 15 行 | 中 | 复杂 Agent |

### 最佳实践

1. ✅ 工具描述要清晰
2. ✅ 参数要有详细说明
3. ✅ 返回值要结构化
4. ✅ 做好错误处理
5. ✅ 限制最大迭代次数
6. ✅ 工具保持独立，不要互相调用

### 推荐

**对于你的项目（Spring Boot）：**
→ 使用 **Spring AI**，自动处理 Function Calling，代码简洁，易于维护。
