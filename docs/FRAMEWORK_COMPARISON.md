# Spring AI vs LangChain4j vs 手写 Agent

## 核心问题：为什么需要框架？

### 手写 Agent 需要处理的问题

如果你要手写一个完整的 Agent，需要实现：

#### 1. 多模型适配（最麻烦）

```java
// OpenAI 格式
{
  "model": "gpt-4",
  "messages": [...],
  "tools": [...]
}

// Claude 格式（完全不同！）
{
  "model": "claude-3-opus",
  "messages": [...],
  "tools": [...]  // 格式不一样
}

// 通义千问格式（又不一样！）
{
  "model": "qwen-max",
  "input": {
    "messages": [...]
  },
  "parameters": {
    "tools": [...]  // 又是不同的格式
  }
}
```

**你需要为每个模型写适配代码！**

#### 2. Function Calling 处理（复杂）

```java
// 1. 定义工具的 JSON Schema
Map<String, Object> toolSchema = new HashMap<>();
toolSchema.put("type", "object");
toolSchema.put("properties", ...);  // 手动构建

// 2. 发送请求给模型
String response = callModel(message, toolSchema);

// 3. 解析模型返回的工具调用
if (response.contains("tool_calls")) {
    List<ToolCall> toolCalls = parseToolCalls(response);  // 手动解析

    // 4. 执行工具
    for (ToolCall call : toolCalls) {
        String result = executeTool(call.name, call.arguments);  // 手动执行

        // 5. 把结果返回给模型
        String finalResponse = callModelWithToolResult(result);  // 手动处理
    }
}
```

**每次都要写这么多代码！**

#### 3. 对话历史管理

```java
// 手动管理对话历史
List<Message> history = new ArrayList<>();
history.add(new Message("user", "你好"));
history.add(new Message("assistant", "你好！"));
history.add(new Message("user", "天气怎么样？"));

// 手动处理 Token 限制
if (calculateTokens(history) > 4000) {
    // 手动截断或摘要
    history = truncateHistory(history);
}
```

#### 4. 流式输出

```java
// 手动处理 SSE
response.setContentType("text/event-stream");
PrintWriter writer = response.getWriter();

// 手动解析流式响应
BufferedReader reader = new BufferedReader(
    new InputStreamReader(connection.getInputStream())
);

String line;
while ((line = reader.readLine()) != null) {
    if (line.startsWith("data: ")) {
        String data = line.substring(6);
        writer.write("data: " + data + "\n\n");
        writer.flush();
    }
}
```

#### 5. 错误处理和重试

```java
// 手动实现重试逻辑
int maxRetries = 3;
int retryCount = 0;

while (retryCount < maxRetries) {
    try {
        return callModel(message);
    } catch (RateLimitException e) {
        retryCount++;
        Thread.sleep(1000 * retryCount);  // 指数退避
    } catch (TimeoutException e) {
        retryCount++;
        Thread.sleep(500);
    }
}

throw new RuntimeException("Max retries exceeded");
```

#### 6. RAG（检索增强生成）

```java
// 手动实现 RAG
// 1. 文档加载
List<Document> docs = loadDocuments("path/to/docs");

// 2. 文本分割
List<Chunk> chunks = splitDocuments(docs, 500);  // 手动分割

// 3. 生成 Embedding
for (Chunk chunk : chunks) {
    float[] embedding = callEmbeddingAPI(chunk.text);  // 手动调用
    chunk.setEmbedding(embedding);
}

// 4. 存储到向量数据库
vectorDB.store(chunks);  // 需要自己集成向量数据库

// 5. 查询时检索
float[] queryEmbedding = callEmbeddingAPI(query);
List<Chunk> relevant = vectorDB.search(queryEmbedding, 5);

// 6. 构建 Prompt
String context = relevant.stream()
    .map(Chunk::getText)
    .collect(Collectors.joining("\n"));
String prompt = "基于以下内容回答：\n" + context + "\n\n问题：" + query;
```

**这些都需要你自己实现！代码量巨大！**

---

## Spring AI 解决了什么问题？

### 1. 统一的模型接口

```java
// Spring AI：一个接口适配所有模型
@Autowired
private ChatClient chatClient;

// 使用 OpenAI
String response = chatClient.call("你好");

// 切换到 Claude，只需要改配置，代码不变！
spring:
  ai:
    openai:
      api-key: xxx
    # 改成
    anthropic:
      api-key: xxx
```

**不需要为每个模型写适配代码！**

### 2. 自动 Function Calling

```java
// Spring AI：自动处理工具调用
@Component
public class WeatherService {

    @Tool(description = "查询天气")
    public String getWeather(String city) {
        return "晴天";
    }
}

// 使用
@Autowired
private ChatClient chatClient;

@Autowired
private WeatherService weatherService;

String response = chatClient.call(
    new Prompt("北京天气怎么样？"),
    ChatOptions.builder()
        .withFunctions(weatherService)  // 自动注册工具
        .build()
);

// Spring AI 自动处理：
// 1. 生成工具的 JSON Schema
// 2. 发送给模型
// 3. 解析模型返回的工具调用
// 4. 执行工具方法
// 5. 把结果返回给模型
// 6. 返回最终响应
```

**一行代码搞定 Function Calling！**

### 3. Spring Boot 自动配置

```yaml
# application.yml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      base-url: https://api.openai.com
      chat:
        options:
          model: gpt-4
          temperature: 0.7
```

```java
// 自动注入，开箱即用
@Autowired
private ChatClient chatClient;

@Autowired
private EmbeddingClient embeddingClient;

@Autowired
private VectorStore vectorStore;
```

**不需要手动创建和配置对象！**

### 4. 流式输出支持

```java
// Spring AI：自动处理流式输出
Flux<String> stream = chatClient.stream("讲个故事");

return stream;  // 直接返回 Flux，Spring WebFlux 自动处理 SSE
```

**不需要手动处理 SSE！**

### 5. RAG 支持

```java
// Spring AI：内置 RAG 支持
@Autowired
private VectorStore vectorStore;

@Autowired
private DocumentReader documentReader;

// 1. 加载文档（自动）
List<Document> docs = documentReader.read();

// 2. 存储到向量数据库（自动生成 Embedding）
vectorStore.add(docs);

// 3. 查询（自动检索 + 生成）
List<Document> relevant = vectorStore.similaritySearch(
    SearchRequest.query("Spring AI").withTopK(5)
);
```

**RAG 只需要几行代码！**

---

## LangChain4j 解决了什么问题？

### 1. 链式调用（Chain）

```java
// LangChain4j：复杂的工作流
Chain chain = SequentialChain.builder()
    .addChain(new LLMChain(model, "总结这段文字：{text}"))
    .addChain(new LLMChain(model, "翻译成英文：{summary}"))
    .addChain(new LLMChain(model, "生成标题：{translation}"))
    .build();

String result = chain.run(Map.of("text", longText));
```

**Spring AI 没有 Chain 抽象！**

### 2. Memory 管理

```java
// LangChain4j：内置 Memory
ChatMemory memory = MessageWindowChatMemory.withMaxMessages(10);

AiServices.builder(Assistant.class)
    .chatLanguageModel(model)
    .chatMemory(memory)  // 自动管理对话历史
    .build();
```

**Spring AI 需要手动管理历史！**

### 3. Agent 框架

```java
// LangChain4j：内置 Agent
Agent agent = Agent.builder()
    .model(model)
    .tools(weatherTool, calculatorTool)
    .agentType(AgentType.REACT)  // ReAct 模式
    .build();

String response = agent.execute("北京天气怎么样？");

// 自动处理：
// 1. Thought: 我需要查询天气
// 2. Action: 调用 weatherTool
// 3. Observation: 晴天
// 4. Thought: 我知道答案了
// 5. Answer: 北京今天是晴天
```

**Spring AI 需要手动实现 Agent 循环！**

### 4. 丰富的工具生态

```java
// LangChain4j：预定义的工具
@Tool
public class WebSearchTool {
    public String search(String query) {
        // 内置 Google Search 集成
    }
}

@Tool
public class WikipediaTool {
    public String search(String query) {
        // 内置 Wikipedia 集成
    }
}
```

**Spring AI 需要自己实现工具！**

---

## 三者对比

### 代码量对比

#### 手写 Agent：实现一个简单的天气查询

```java
// 1. 定义工具 Schema（50 行）
public class ToolSchemaBuilder {
    public Map<String, Object> buildWeatherToolSchema() {
        Map<String, Object> schema = new HashMap<>();
        // ... 50 行代码
        return schema;
    }
}

// 2. 调用模型（100 行）
public class ModelClient {
    public String callModel(String message, List<Map<String, Object>> tools) {
        // HTTP 请求
        // 错误处理
        // 重试逻辑
        // ... 100 行代码
    }
}

// 3. 解析工具调用（80 行）
public class ToolCallParser {
    public List<ToolCall> parse(String response) {
        // JSON 解析
        // 错误处理
        // ... 80 行代码
    }
}

// 4. 执行工具（50 行）
public class ToolExecutor {
    public String execute(ToolCall call) {
        // 路由到具体工具
        // 参数解析
        // ... 50 行代码
    }
}

// 5. Agent 循环（100 行）
public class Agent {
    public String execute(String message) {
        // 循环处理
        // 状态管理
        // ... 100 行代码
    }
}

// 总计：约 380 行代码
```

#### Spring AI：实现相同功能

```java
@Component
public class WeatherTool {
    @Tool(description = "查询天气")
    public String getWeather(String city) {
        return "晴天";
    }
}

@Service
public class AgentService {
    @Autowired
    private ChatClient chatClient;

    @Autowired
    private WeatherTool weatherTool;

    public String chat(String message) {
        return chatClient.call(
            new Prompt(message),
            ChatOptions.builder()
                .withFunctions(weatherTool)
                .build()
        );
    }
}

// 总计：约 20 行代码
```

#### LangChain4j：实现相同功能

```java
interface Assistant {
    String chat(String message);
}

@Component
public class WeatherTool {
    @Tool
    public String getWeather(String city) {
        return "晴天";
    }
}

@Configuration
public class AgentConfig {
    @Bean
    public Assistant assistant(ChatLanguageModel model, WeatherTool tool) {
        return AiServices.builder(Assistant.class)
            .chatLanguageModel(model)
            .tools(tool)
            .build();
    }
}

// 总计：约 25 行代码
```

### 功能对比表

| 功能 | 手写 Agent | Spring AI | LangChain4j |
|------|-----------|-----------|-------------|
| **多模型支持** | ❌ 需要自己适配 | ✅ 统一接口 | ✅ 统一接口 |
| **Function Calling** | ❌ 手动实现（100+ 行） | ✅ 自动处理 | ✅ 自动处理 |
| **对话历史** | ❌ 手动管理 | ⚠️ 需要手动 | ✅ 内置 Memory |
| **流式输出** | ❌ 手动处理 SSE | ✅ 自动支持 | ✅ 自动支持 |
| **RAG** | ❌ 全部手动（200+ 行） | ✅ 内置支持 | ✅ 内置支持 |
| **Agent 框架** | ❌ 手动实现循环 | ⚠️ 需要手动 | ✅ 内置 Agent |
| **Chain 抽象** | ❌ 没有 | ❌ 没有 | ✅ 有 |
| **错误重试** | ❌ 手动实现 | ✅ 自动重试 | ✅ 自动重试 |
| **Spring 集成** | ⚠️ 需要适配 | ✅ 原生支持 | ⚠️ 需要适配 |
| **学习曲线** | 低（自己控制） | 中 | 高 |
| **代码量** | 多（500+ 行） | 少（50 行） | 少（50 行） |
| **灵活性** | 高 | 中 | 中 |
| **维护成本** | 高 | 低 | 低 |

### 适用场景对比

#### 手写 Agent

**适合：**
- ✅ 学习 AI 原理
- ✅ 需要极致的控制
- ✅ 非常简单的场景（只调用一次模型）
- ✅ 不想引入依赖

**不适合：**
- ❌ 生产环境
- ❌ 需要支持多个模型
- ❌ 需要复杂的 Agent 逻辑
- ❌ 需要 RAG

#### Spring AI

**适合：**
- ✅ Spring Boot 项目
- ✅ 需要多模型支持
- ✅ 需要 Function Calling
- ✅ 需要 RAG
- ✅ 简单到中等复杂度的 Agent

**不适合：**
- ❌ 需要复杂的 Chain
- ❌ 需要内置的 Memory 管理
- ❌ 需要预定义的工具生态

#### LangChain4j

**适合：**
- ✅ 需要复杂的工作流（Chain）
- ✅ 需要内置的 Agent 框架
- ✅ 需要丰富的工具生态
- ✅ 需要 Memory 管理
- ✅ 复杂的 AI 应用

**不适合：**
- ❌ 简单的场景（过度设计）
- ❌ 需要深度 Spring 集成
- ❌ 团队不熟悉 LangChain 概念

---

## 实际例子对比

### 场景：实现一个能查询天气和计算的 Agent

#### 手写实现（约 500 行）

```java
// ModelClient.java (150 行)
public class ModelClient {
    private final String apiKey;
    private final String baseUrl;
    private final OkHttpClient httpClient;

    public ModelResponse call(List<Message> messages, List<Tool> tools) {
        // 1. 构建请求 JSON
        Map<String, Object> request = new HashMap<>();
        request.put("model", "gpt-4");
        request.put("messages", convertMessages(messages));
        request.put("tools", convertTools(tools));

        // 2. 发送 HTTP 请求
        Request httpRequest = new Request.Builder()
            .url(baseUrl + "/chat/completions")
            .header("Authorization", "Bearer " + apiKey)
            .post(RequestBody.create(
                MediaType.parse("application/json"),
                new Gson().toJson(request)
            ))
            .build();

        // 3. 处理响应
        try (Response response = httpClient.newCall(httpRequest).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("API call failed: " + response.code());
            }

            String body = response.body().string();
            return parseResponse(body);
        } catch (IOException e) {
            throw new RuntimeException("API call failed", e);
        }
    }

    private List<Map<String, Object>> convertMessages(List<Message> messages) {
        // ... 30 行
    }

    private List<Map<String, Object>> convertTools(List<Tool> tools) {
        // ... 50 行
    }

    private ModelResponse parseResponse(String body) {
        // ... 40 行
    }
}

// Agent.java (200 行)
public class Agent {
    private final ModelClient modelClient;
    private final Map<String, Tool> tools;
    private final int maxIterations;

    public String execute(String userMessage) {
        List<Message> messages = new ArrayList<>();
        messages.add(new Message("user", userMessage));

        int iteration = 0;
        while (iteration < maxIterations) {
            // 1. 调用模型
            ModelResponse response = modelClient.call(messages, new ArrayList<>(tools.values()));

            // 2. 检查是否需要调用工具
            if (response.getToolCalls() == null || response.getToolCalls().isEmpty()) {
                // 没有工具调用，返回结果
                return response.getContent();
            }

            // 3. 执行工具调用
            messages.add(new Message("assistant", response.getContent(), response.getToolCalls()));

            for (ToolCall toolCall : response.getToolCalls()) {
                Tool tool = tools.get(toolCall.getName());
                if (tool == null) {
                    throw new RuntimeException("Tool not found: " + toolCall.getName());
                }

                // 解析参数
                Map<String, Object> arguments = parseArguments(toolCall.getArguments());

                // 执行工具
                String result = tool.execute(arguments);

                // 添加工具结果到消息
                messages.add(new Message("tool", result, toolCall.getId()));
            }

            iteration++;
        }

        throw new RuntimeException("Max iterations exceeded");
    }

    private Map<String, Object> parseArguments(String arguments) {
        // ... 30 行
    }
}

// Tool.java (50 行)
public abstract class Tool {
    private final String name;
    private final String description;
    private final Map<String, Object> parameters;

    public abstract String execute(Map<String, Object> arguments);

    public Map<String, Object> toSchema() {
        // ... 30 行
    }
}

// WeatherTool.java (30 行)
public class WeatherTool extends Tool {
    public WeatherTool() {
        super("get_weather", "查询天气", buildParameters());
    }

    private static Map<String, Object> buildParameters() {
        // ... 20 行
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String city = (String) arguments.get("city");
        return "晴天";
    }
}

// CalculatorTool.java (40 行)
public class CalculatorTool extends Tool {
    // ... 类似实现
}

// Message.java (30 行)
public class Message {
    // ... 消息类
}

// 总计：约 500 行代码
```

#### Spring AI 实现（约 50 行）

```java
// WeatherTool.java
@Component
public class WeatherTool {
    @Tool(description = "查询指定城市的天气")
    public String getWeather(@ToolParam(description = "城市名称") String city) {
        return "晴天";
    }
}

// CalculatorTool.java
@Component
public class CalculatorTool {
    @Tool(description = "计算数学表达式")
    public double calculate(@ToolParam(description = "数学表达式") String expression) {
        // 使用 ScriptEngine 或自己实现
        return 42.0;
    }
}

// AgentService.java
@Service
public class AgentService {
    private final ChatClient chatClient;
    private final WeatherTool weatherTool;
    private final CalculatorTool calculatorTool;

    public AgentService(ChatClient.Builder builder,
                       WeatherTool weatherTool,
                       CalculatorTool calculatorTool) {
        this.chatClient = builder.build();
        this.weatherTool = weatherTool;
        this.calculatorTool = calculatorTool;
    }

    public String chat(String message) {
        return chatClient.prompt()
            .user(message)
            .functions(weatherTool, calculatorTool)
            .call()
            .content();
    }
}

// application.yml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}
      chat:
        options:
          model: gpt-4

// 总计：约 50 行代码
```

#### LangChain4j 实现（约 40 行）

```java
// Assistant.java
interface Assistant {
    String chat(String message);
}

// Tools.java
@Component
public class Tools {
    @Tool("查询指定城市的天气")
    public String getWeather(String city) {
        return "晴天";
    }

    @Tool("计算数学表达式")
    public double calculate(String expression) {
        return 42.0;
    }
}

// AgentConfig.java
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

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
            .apiKey(System.getenv("OPENAI_API_KEY"))
            .modelName("gpt-4")
            .build();
    }
}

// 总计：约 40 行代码
```

---

## 总结

### 什么时候手写？

- ✅ 学习 AI 原理
- ✅ 非常简单的场景（只调用一次模型，不需要工具）
- ✅ 需要极致的性能优化
- ✅ 不想引入额外依赖

### 什么时候用 Spring AI？

- ✅ Spring Boot 项目（原生集成）
- ✅ 需要多模型支持
- ✅ 需要 Function Calling
- ✅ 需要 RAG
- ✅ 简单到中等复杂度的 Agent
- ✅ 团队熟悉 Spring 生态

### 什么时候用 LangChain4j？

- ✅ 需要复杂的工作流（Chain）
- ✅ 需要内置的 Agent 框架（ReAct、Plan-and-Execute）
- ✅ 需要丰富的工具生态
- ✅ 需要 Memory 管理
- ✅ 复杂的 AI 应用
- ✅ 团队熟悉 LangChain 概念

### 推荐

**对于大多数 Java 项目：**
- 如果是 Spring Boot 项目 → **Spring AI**
- 如果需要复杂的 Agent 逻辑 → **LangChain4j**
- 如果只是简单调用模型 → **手写**（几十行代码）

**对于你的项目：**
- 你已经在用 Spring Boot
- 需要 Function Calling
- 需要支持多个模型

→ **Spring AI 是最佳选择！**
