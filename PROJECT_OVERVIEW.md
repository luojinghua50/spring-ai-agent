# Spring AI Agent 项目概览

## 项目信息

- **项目名称**: Spring AI Multi-Model Agent
- **版本**: 1.0.0
- **技术栈**: Spring Boot 3.2.5 + Spring AI 1.0.0-M1
- **Java版本**: 17+
- **构建工具**: Maven

## 核心功能

### 1. 多模型支持
- ✅ **OpenAI** (GPT-4)
- ✅ **Claude** (Claude 3.5 Sonnet)
- ✅ **千问** (Qwen-Max)
- ✅ **豆包** (Doubao-Pro-32k)

### 2. Agent能力
- ✅ **ReAct模式**: 推理(Reasoning) + 行动(Acting)循环
- ✅ **Function Calling**: 工具调用能力
- ✅ **对话记忆**: 支持多轮对话上下文
- ✅ **工具系统**: 可扩展的工具注册机制

### 3. 内置工具
- ✅ **计算器工具**: 支持数学表达式计算
- ✅ **天气查询工具**: 模拟天气查询（可对接真实API）

## 项目架构

```
┌─────────────────────────────────────────────────────────┐
│                    REST API Layer                        │
│                  (AgentController)                       │
└────────────────────┬────────────────────────────────────┘
                     │
┌────────────────────▼────────────────────────────────────┐
│                  Agent Layer                             │
│         (ReactAgent + AgentExecutor)                     │
└────────┬──────────────────────────────┬─────────────────┘
         │                              │
┌────────▼────────────┐      ┌─────────▼──────────────────┐
│   Model Providers   │      │     Tool System            │
│  - OpenAI           │      │  - ToolRegistry            │
│  - Claude           │      │  - CalculatorTool          │
│  - Qwen             │      │  - WeatherTool             │
│  - Doubao           │      │  - Custom Tools...         │
└─────────────────────┘      └────────────────────────────┘
         │
┌────────▼────────────────────────────────────────────────┐
│              Memory Management                           │
│        (ConversationMemory + MemoryStore)                │
└─────────────────────────────────────────────────────────┘
```

## 核心类说明

### 接口层
- **ModelProvider**: 统一的模型提供者接口
- **Agent**: Agent核心接口
- **AgentTool**: 工具接口

### 实现层
- **ReactAgent**: ReAct模式Agent实现
- **AgentExecutor**: Agent执行器，负责模型选择和执行
- **OpenAIProvider/ClaudeProvider/QwenProvider/DoubaoProvider**: 各模型适配器
- **ToolRegistry**: 工具注册表
- **ConversationMemory**: 对话记忆管理

### 控制层
- **AgentController**: REST API控制器

## API接口

### POST /api/agent/chat
聊天接口，支持多模型和工具调用。

**请求示例**:
```json
{
  "message": "帮我计算 123 * 456",
  "model": "openai",
  "conversationId": "optional-conversation-id"
}
```

**响应示例**:
```json
{
  "response": "56088",
  "model": "openai",
  "toolCalls": [
    {
      "tool": "calculator",
      "input": "{\"expression\": \"123 * 456\"}",
      "output": "56088"
    }
  ],
  "steps": [
    {
      "thought": "使用工具 calculator",
      "action": "calculator",
      "observation": "56088"
    }
  ]
}
```

### GET /api/agent/health
健康检查接口。

## 配置说明

### application.yml
```yaml
# 服务端口
server:
  port: 8080

# Spring AI配置
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY}

# Agent配置
agent:
  default-model: openai      # 默认模型
  max-iterations: 5          # ReAct最大迭代次数

# 模型配置
models:
  claude:
    api-key: ${CLAUDE_API_KEY}
  qwen:
    api-key: ${QWEN_API_KEY}
  doubao:
    api-key: ${DOUBAO_API_KEY}
    endpoint: https://ark.cn-beijing.volces.com/api/v3
```

## 扩展开发

### 添加新模型
1. 实现 `ModelProvider` 接口
2. 添加 `@Component("model-name")` 注解
3. 在配置文件中添加API密钥配置

### 添加新工具
1. 实现 `AgentTool` 接口
2. 添加 `@Component` 注解
3. Spring会自动注册到 `ToolRegistry`

### 示例：添加搜索工具
```java
@Component
public class SearchTool implements AgentTool {
    @Override
    public String getName() {
        return "web_search";
    }

    @Override
    public String getDescription() {
        return "搜索互联网信息";
    }

    @Override
    public Map<String, Object> getParameters() {
        return Map.of(
            "type", "object",
            "properties", Map.of(
                "query", Map.of(
                    "type", "string",
                    "description", "搜索关键词"
                )
            ),
            "required", new String[]{"query"}
        );
    }

    @Override
    public String execute(String arguments) {
        // 实现搜索逻辑
        return "搜索结果...";
    }
}
```

## 测试

### 单元测试
```bash
mvn test
```

### 集成测试
```bash
# 启动应用
mvn spring-boot:run

# 运行测试脚本
./test-api.sh      # Linux/Mac
test-api.bat       # Windows
```

## 性能指标

- **启动时间**: ~10秒
- **内存占用**: ~500MB
- **响应时间**: 取决于模型API响应时间（通常1-5秒）
- **并发支持**: 支持多线程并发请求

## 依赖版本

| 依赖 | 版本 |
|------|------|
| Spring Boot | 3.2.5 |
| Spring AI | 1.0.0-M1 |
| Anthropic SDK | 0.1.0 |
| DashScope SDK | 2.12.0 |
| Volcengine SDK | 1.0.23 |
| Lombok | 1.18.30 |

## 文件清单

```
spring-ai-agent/
├── README.md                    # 项目说明
├── DEPLOYMENT.md                # 部署指南
├── PROJECT_OVERVIEW.md          # 项目概览（本文件）
├── pom.xml                      # Maven配置
├── start.sh / start.bat         # 启动脚本
├── test-api.sh / test-api.bat   # API测试脚本
├── .gitignore                   # Git忽略文件
├── src/main/java/com/agent/
│   ├── SpringAiAgentApplication.java
│   ├── config/                  # 配置类
│   ├── controller/              # 控制器
│   ├── core/                    # 核心Agent实现
│   ├── model/                   # 模型适配器
│   ├── tool/                    # 工具实现
│   ├── memory/                  # 记忆管理
│   └── dto/                     # 数据传输对象
├── src/main/resources/
│   ├── application.yml          # 应用配置
│   └── application-example.yml  # 配置示例
└── src/test/java/com/agent/
    ├── AgentIntegrationTest.java
    └── ModelProviderTest.java
```

## 后续规划

### 短期目标
- [ ] 添加更多工具（搜索、数据库查询等）
- [ ] 支持流式响应
- [ ] 添加API限流和鉴权
- [ ] 完善错误处理和重试机制

### 长期目标
- [ ] 支持更多模型（Gemini、文心一言等）
- [ ] 实现Plan-and-Execute模式
- [ ] 添加向量数据库支持（RAG）
- [ ] Web UI界面
- [ ] 多Agent协作

## 常见问题

### Q: 如何切换默认模型？
A: 修改 `application.yml` 中的 `agent.default-model` 配置。

### Q: 如何增加ReAct迭代次数？
A: 修改 `application.yml` 中的 `agent.max-iterations` 配置。

### Q: 工具调用不生效？
A: 确保模型支持Function Calling，并检查工具定义格式是否正确。

### Q: 如何对接真实的天气API？
A: 修改 `WeatherTool.java`，替换模拟数据为真实API调用。

## 贡献指南

欢迎提交Issue和Pull Request！

1. Fork本项目
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启Pull Request

## 许可证

MIT License

## 联系方式

如有问题，请提交Issue或查看文档。
