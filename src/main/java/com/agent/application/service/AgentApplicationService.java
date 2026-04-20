package com.agent.application.service;

import com.agent.domain.model.agent.Agent;
import com.agent.domain.model.agent.ExecutionResult;
import com.agent.domain.model.conversation.Conversation;
import com.agent.domain.model.conversation.Message;
import com.agent.domain.model.tool.Tool;
import com.agent.domain.model.tool.ToolCall;
import com.agent.domain.model.tool.ToolDefinition;
import com.agent.domain.repository.ToolRepository;
import com.agent.domain.service.AgentExecutionDomainService;
import com.agent.domain.service.ConversationManagementDomainService;
import com.agent.infrastructure.adapter.model.ModelProviderAdapter;
import com.agent.infrastructure.adapter.model.ModelProviderFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

/**
 * Agent应用服务
 * 协调领域服务完成Agent执行流程
 */
@Slf4j
@Service
public class AgentApplicationService {

    private final AgentExecutionDomainService agentExecutionService;
    private final ConversationManagementDomainService conversationService;
    private final List<Tool> allTools;  // 使用合并后的工具列表
    private final ModelProviderFactory modelProviderFactory;

    @Value("${agent.max-iterations:5}")
    private int maxIterations;

    @Value("${agent.default-model:claude}")
    private String defaultModel;

    public AgentApplicationService(
        AgentExecutionDomainService agentExecutionService,
        ConversationManagementDomainService conversationService,
        List<Tool> allToolsForAgent,  // 注入合并后的工具列表
        ModelProviderFactory modelProviderFactory
    ) {
        this.agentExecutionService = agentExecutionService;
        this.conversationService = conversationService;
        this.allTools = allToolsForAgent;
        this.modelProviderFactory = modelProviderFactory;
    }

    /**
     * 执行Agent聊天
     */
    public AgentResponse chat(String message, String modelName, String conversationId) {
        log.info("开始执行Agent聊天 - 模型: {}, 对话ID: , 消息: {}", modelName, conversationId, message);

        try {
            // 获取或创建对话
            log.debug("获取或创建对话: {}", conversationId);
            Conversation conversation = conversationService.getOrCreateConversation(conversationId);
            conversation.addUserMessage(message);

            // 创建Agent
            log.debug("创建Agent - 模型: {}, 最大迭代次数: {}", modelName, maxIterations);
            Agent agent = new Agent(modelName, maxIterations);

            // 获取所有工具（包括内部和外部）
            log.debug("获取所有工具");
            List<Tool> tools = allTools;
            log.debug("找到 {} 个工具", tools.size());

            // 获取模型提供者
            log.debug("获取模型提供者: {}", modelName);
            ModelProviderAdapter modelProvider;
            try {
                modelProvider = modelProviderFactory.getProvider(modelName);
            } catch (IllegalArgumentException e) {
                log.warn("模型 {} 不可用，使用默认模型: {}", modelName, defaultModel);
                modelProvider = modelProviderFactory.getProvider(defaultModel);
            }
            log.info("使用模型提供者: {}", modelProvider.getModelName());

            // 创建适配器
            var port = new ModelProviderPortAdapter(modelProvider);

            // 执行Agent
            log.info("开始执行Agent");
            ExecutionResult result = agentExecutionService.execute(agent, conversation, tools, port);
            log.info("Agent执行完成 - 成功: {}, 响应长度: {}",
                result.success(),
                result.response() != null ? result.response().length() : 0);

            // 保存助手回复
            if (result.success() && result.response() != null) {
                conversation.addAssistantMessage(result.response());
            }

            // 保存对话
            conversationService.saveConversation(conversation);

            return new AgentResponse(
                result.response(),
                modelProvider.getModelName(),
                result.toolCalls(),
                result.steps()
            );
        } catch (Exception e) {
            // 获取完整的堆栈跟踪
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            e.printStackTrace(pw);
            String stackTrace = sw.toString();

            log.error("Agent执行失败 - 模型: {}, 对话ID: {}", modelName, conversationId);
            log.error("异常类型: {}", e.getClass().getName());
            log.error("异常消息: {}", e.getMessage());
            log.error("完整堆栈跟踪:\n{}", stackTrace);

            // 同时打印到标准错误输出，确保在控制台可见
            System.err.println("=== Agent执行失败 ===");
            System.err.println("模型: " + modelName);
            System.err.println("异常: " + e.getClass().getName());
            System.err.println("消息: " + e.getMessage());
            e.printStackTrace(System.err);
            System.err.println("===================");

            return new AgentResponse(
                "执行失败: " + e.getMessage() + "\n详细信息请查看日志",
                modelName,
                List.of(),
                List.of()
            );
        }
    }

    /**
     * 模型提供者端口适配器
     */
    private static class ModelProviderPortAdapter implements AgentExecutionDomainService.ModelProviderPort {
        private final ModelProviderAdapter adapter;

        public ModelProviderPortAdapter(ModelProviderAdapter adapter) {
            this.adapter = adapter;
        }

        @Override
        public AgentExecutionDomainService.ModelResponse chat(List<Message> messages, List<ToolDefinition> tools) {
            ModelProviderAdapter.ModelResponse response = adapter.chat(messages, tools);
            return new AgentExecutionDomainService.ModelResponse(
                response.content(),
                response.toolCalls(),
                response.finishReason()
            );
        }

        @Override
        public String getModelName() {
            return adapter.getModelName();
        }
    }
}
