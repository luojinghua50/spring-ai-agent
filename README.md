# Spring AI Multi-Model Agent (DDD架构)

基于Spring AI框架的多模型AI Agent开发项目，采用DDD（领域驱动设计）架构，支持OpenAI、Claude、Claude Code、千问、豆包五种大模型。

## 功能特性

- ✅ 支持5种主流大模型（OpenAI、Claude、Claude Code、千问、豆包）
- ✅ **DDD四层架构**（接口层、应用层、领域层、基础设施层）
- ✅ ReAct模式Agent实现（推理+行动循环）
- ✅ Function Calling工具调用
- ✅ 对话记忆管理
- ✅ 可扩展的工具系统
- ✅ REST API接口
- ✅ 清晰的职责划分和依赖管理

## 技术栈

- Spring Boot 3.2.5
- Spring AI 1.0.0-M1
- Java 17
- Maven
- DDD架构模式

## 架构设计

### DDD四层架构

```
com.agent/
├── interfaces/              # 用户接口层
│   ├── rest/               # REST API控制器
│   │   ├── AgentController.java
│   │   └── ConfigController.java
│   └── dto/                # 数据传输对象
│       ├── AgentRequest.java
│       └── AgentResponse.java
│
├── application/            # 应用层
│   ├── service/           # 应用服务（编排领域服务）
│   │   ├── AgentApplicationService.java
│   │   └── ConfigApplicationService.java
│   └── assembler/         # DTO组装器
│
├── domain/                # 领域层
│   ├── model/            # 聚合根、实体、值对象
│   │   ├── conversation/
│   │   │   ├── Conversation.java          # 对话聚合根
│   │   │   ├── Message.java               # 消息值对象
│   │   │   └── ConversationId.java        # 对话ID值对象
│   │   ├── agent/
│   │   │   ├── Agent.java                 # Agent聚合根
│   │   │   ├── ExecutionContext.java      # 执行上下文实体
│   │   │   ├── ExecutionStep.java         # 执行步骤值对象
│   │   │   └── ExecutionResult.java       # 执行结果值对象
│   │   └── tool/
│   │       ├── Tool.java                  # 工具聚合根
│   │       ├── ToolCall.java              # 工具调用值对象
│   │       └── ToolDefinition.java        # 工具定义值对象
│   ├── service/          # 领域服务
│   │   ├── AgentExecutionDomainService.java
│   │   ├── ToolExecutionDomainService.java
│   │   └── ConversationManagementDomainService.java
│   └── repository/       # 仓储接口
│       ├── ConversationRepository.java
│       ├── ToolRepository.java
│       └── ModelConfigRepository.java
│
└── infrastructure/        # 基础设施层
    ├── adapter/          # 外部服务适配器
    │   └── model/
    │       ├── ModelProviderAdapter.java      # 模型适配器接口
    │       └── OpenAIProviderAdapter.java     # OpenAI适配器实现
    ├── repository/       # 仓储实现
    │   ├── InMemoryConversationRepository.java
    │   ├── InMemoryToolRepository.java
    │   └── InMemoryModelConfigRepository.java
    ├── config/          # Spring配置
    │   ├── BeanConfig.java
    │   └── ModelAdapterConfig.java
    └── tool/            # 工具实现
        ├── CalculatorTool.java
        └── WeatherTool.java
```

### 核心设计理念

#### 1. 聚合根
- **Conversation（对话）**：管理对话生命周期和消息历史
- **Agent（智能体）**：封装智能体执行策略
- **Tool（工具）**：封装工具定义和执行逻辑

#### 2. 值对象
使用Java Record实现不可变值对象：
- `Message`：消息
- `ToolCall`：工具调用
- `ExecutionStep`：执行步骤
- `ConversationId`：对话ID
- `ModelConfig`：模型配置

#### 3. 领域服务
- **AgentExecutionDomainService**：Agent执行逻辑
- **ToolExecutionDomainService**：工具执行编排
- **ConversationManagementDomainService**：对话管理

#### 4. 依赖方向
```
interfaces → application → domain ← infrastructure
```
- 领域层不依赖任何其他层
- 基础设施层实现领域层定义的接口

## 快速开始

### 1. 配置API密钥

复制配置示例文件：
```bash
cp src/main/resources/application-example.yml src/main/resources/application.yml
```

编辑 `application.yml`，填入你的API密钥：
```yaml
spring:
  ai:
    openai:
      api-key: your-openai-api-key

models:
  claude:
    api-key: your-claude-api-key
  qwen:
    api-key: your-qwen-api-key
  doubao:
    api-key: your-doubao-api-key
```

或者通过环境变量配置：
```bash
export OPENAI_API_KEY=your-openai-api-key
export CLAUDE_API_KEY=your-claude-api-key
export QWEN_API_KEY=your-qwen-api-key
export DOUBAO_API_KEY=your-doubao-api-key
```

### 2. 编译运行

```bash
# 编译
mvn clean package

# 运行
mvn spring-boot:run
```

### 3. 测试API

```bash
# 使用OpenAI模型
curl -X POST http://localhost:8080/api/agent/chat \
  -H "Content-Type: application/json" \
  -d '{
    "message": "帮我计算 123 * 456",
    "model": "openai"
  }'

# 健康检查
curl http://localhost:8080/api/agent/health
```

## API文档

### POST /api/agent/chat

聊天接口，支持工具调用。

**请求参数：**
```json
{
  "message": "用户消息",
  "model": "openai|claude|qwen|doubao",
  "conversationId": "对话ID（可选）"
}
```

**响应：**
```json
{
  "response": "Agent的回复",
  "model": "使用的模型",
  "toolCalls": [
    {
      "tool": "工具名称",
      "input": "工具输入",
      "output": "工具输出"
    }
  ],
  "steps": [
    {
      "thought": "思考过程",
      "action": "执行的动作",
      "observation": "观察结果"
    }
  ]
}
```

### GET /api/agent/health

健康检查接口。

## 扩展开发

### 添加新工具

1. 继承 `Tool` 抽象类：
```java
public class MyTool extends Tool {
    public MyTool() {
        super(
            "my_tool",
            "工具描述",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "param1", Map.of("type", "string", "description", "参数描述")
                ),
                "required", new String[]{"param1"}
            )
        );
    }

    @Override
    public String execute(String arguments) {
        validateArguments(arguments);
        Map<String, Object> args = parseArguments(arguments);
        // 实现工具逻辑
        return "执行结果";
    }
}
```

2. 在 `BeanConfig` 中注册工具：
```java
@Bean
public ToolRepository toolRepository() {
    InMemoryToolRepository repository = new InMemoryToolRepository();
    repository.register(new CalculatorTool());
    repository.register(new WeatherTool());
    repository.register(new MyTool());  // 注册新工具
    return repository;
}
```

### 添加新模型

1. 实现 `ModelProviderAdapter` 接口：
```java
@Slf4j
public class MyModelProviderAdapter implements ModelProviderAdapter {
    @Override
    public ModelResponse chat(List<Message> messages, List<ToolDefinition> tools) {
        // 实现模型调用逻辑
    }

    @Override
    public String getModelName() {
        return "my-model";
    }

    @Override
    public boolean supportsFunctionCalling() {
        return true;
    }
}
```

2. 在 `BeanConfig` 中注册适配器：
```java
@Bean("my-model")
public ModelProviderAdapter myModelProviderAdapter() {
    return new MyModelProviderAdapter();
}
```

## 测试

```bash
# 运行所有测试
mvn test

# 运行特定测试
mvn test -Dtest=AgentIntegrationTest
```

## DDD架构优势

1. **清晰的职责划分**：每一层都有明确的职责
2. **高内聚低耦合**：领域层独立，不依赖外部框架
3. **易于测试**：领域层可以进行纯Java单元测试
4. **易于扩展**：新增功能只需实现相应接口
5. **易于维护**：代码组织清晰，便于理解和修改

## 常见问题

### 1. API密钥配置错误
确保在 `application.yml` 或环境变量中正确配置了API密钥。

### 2. 模型调用失败
检查网络连接和API密钥是否有效。某些模型可能需要特定的网络环境。

### 3. 工具调用不生效
确保模型支持Function Calling功能，并且工具定义格式正确。

## 许可证

MIT License

## 贡献

欢迎提交Issue和Pull Request！
