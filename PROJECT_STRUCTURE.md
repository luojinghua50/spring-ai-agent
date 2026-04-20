# Spring AI DDD架构项目结构

## 完整目录树

```
src/main/java/com/agent/
├── SpringAiAgentApplication.java          # 应用启动类
│
├── interfaces/                            # 接口层（用户接口）
│   ├── rest/                             # REST API控制器
│   │   ├── AgentController.java          # Agent聊天接口
│   │   └── ConfigController.java         # 配置管理接口
│   └── dto/                              # 数据传输对象
│       ├── AgentRequest.java             # 请求DTO
│       └── AgentResponse.java            # 响应DTO
│
├── application/                          # 应用层（应用服务）
│   ├── service/                          # 应用服务
│   │   ├── AgentApplicationService.java  # Agent应用服务
│   │   ├── ConfigApplicationService.java # 配置应用服务
│   │   └── AgentResponse.java            # 应用层响应对象
│   └── assembler/                        # DTO组装器（预留）
│
├── domain/                               # 领域层（核心业务逻辑）
│   ├── model/                            # 领域模型
│   │   ├── conversation/                 # 对话聚合
│   │   │   ├── Conversation.java         # 对话聚合根
│   │   │   ├── Message.java              # 消息值对象
│   │   │   └── ConversationId.java       # 对话ID值对象
│   │   ├── agent/                        # Agent聚合
│   │   │   ├── Agent.java                # Agent聚合根
│   │   │   ├── ExecutionContext.java     # 执行上下文实体
│   │   │   ├── ExecutionStep.java        # 执行步骤值对象
│   │   │   ├── ExecutionResult.java      # 执行结果值对象
│   │   │   └── ModelConfig.java          # 模型配置值对象
│   │   └── tool/                         # 工具聚合
│   │       ├── Tool.java                 # 工具聚合根（抽象类）
│   │       ├── ToolCall.java             # 工具调用值对象
│   │       └── ToolDefinition.java       # 工具定义值对象
│   ├── service/                          # 领域服务
│   │   ├── AgentExecutionDomainService.java        # Agent执行服务
│   │   ├── ToolExecutionDomainService.java         # 工具执行服务
│   │   └── ConversationManagementDomainService.java # 对话管理服务
│   └── repository/                       # 仓储接口
│       ├── ConversationRepository.java   # 对话仓储接口
│       ├── ToolRepository.java           # 工具仓储接口
│       └── ModelConfigRepository.java    # 模型配置仓储接口
│
└── infrastructure/                       # 基础设施层（技术实现）
    ├── adapter/                          # 外部服务适配器
    │   └── model/                        # 模型适配器
    │       ├── ModelProviderAdapter.java # 模型适配器接口
    │       └── OpenAIProviderAdapter.java # OpenAI适配器实现
    ├── repository/                       # 仓储实现
    │   ├── InMemoryConversationRepository.java # 内存对话仓储
    │   ├── InMemoryToolRepository.java         # 内存工具仓储
    │   └── InMemoryModelConfigRepository.java  # 内存配置仓储
    ├── config/                           # Spring配置
    │   ├── BeanConfig.java               # DDD Bean配置
    │   └── ModelAdapterConfig.java       # 模型配置
    └── tool/                             # 工具实现
        ├── CalculatorTool.java           # 计算器工具
        └── WeatherTool.java              # 天气查询工具
```

## 文件统计

- **总计**: 34个Java文件
- **接口层**: 4个文件
- **应用层**: 3个文件
- **领域层**: 17个文件
- **基础设施层**: 10个文件

## 依赖关系

```
┌─────────────┐
│ interfaces  │ ──┐
└─────────────┘   │
                  ▼
┌─────────────┐   ┌─────────────┐
│ application │──▶│   domain    │◀──┐
└─────────────┘   └─────────────┘   │
                                    │
                  ┌─────────────────┘
                  │
            ┌─────────────────┐
            │ infrastructure  │
            └─────────────────┘
```

## 核心概念

### 聚合根（Aggregate Root）
1. **Conversation** - 管理对话生命周期
2. **Agent** - 管理Agent执行状态
3. **Tool** - 管理工具定义和执行

### 值对象（Value Object）
- ConversationId, Message, ToolCall, ToolDefinition
- ExecutionStep, ExecutionResult, ModelConfig

### 领域服务（Domain Service）
- AgentExecutionDomainService - 核心执行逻辑
- ToolExecutionDomainService - 工具执行编排
- ConversationManagementDomainService - 对话管理

### 仓储（Repository）
- 接口定义在领域层
- 实现在基础设施层
- 当前使用内存实现，可轻松切换到JPA

## 设计原则

1. **依赖倒置**: 领域层定义接口，基础设施层实现
2. **单一职责**: 每个类只负责一个职责
3. **开闭原则**: 对扩展开放，对修改关闭
4. **接口隔离**: 接口精简，职责明确
5. **依赖注入**: 使用构造器注入，便于测试
