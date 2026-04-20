package com.agent.domain.service;

import com.agent.domain.model.agent.Agent;
import com.agent.domain.model.agent.ExecutionResult;
import com.agent.domain.model.agent.ExecutionStep;
import com.agent.domain.model.conversation.Conversation;
import com.agent.domain.model.conversation.Message;
import com.agent.domain.model.tool.Tool;
import com.agent.domain.model.tool.ToolCall;
import com.agent.domain.model.tool.ToolDefinition;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Agent执行领域服务
 * 从ReactAgent提取的核心ReAct执行逻辑
 */
@Slf4j
public class AgentExecutionDomainService {

    private final ToolExecutionDomainService toolExecutionService;

    public AgentExecutionDomainService(ToolExecutionDomainService toolExecutionService) {
        this.toolExecutionService = toolExecutionService;
    }

    /**
     * 执行Agent的ReAct循环
     */
    public ExecutionResult execute(Agent agent, Conversation conversation, List<Tool> tools, ModelProviderPort modelProvider) {
        agent.reset();

        while (agent.shouldContinue()) {
            agent.getContext().incrementIteration();

            // 构建提示词
            String prompt = buildPrompt(conversation, tools);
            List<Message> messages = new ArrayList<>(conversation.getMessages());
            messages.add(Message.systemMessage(prompt));

            // 调用模型
            List<ToolDefinition> toolDefinitions = tools.stream()
                .map(Tool::toDefinition)
                .toList();

            ModelResponse response = modelProvider.chat(messages, toolDefinitions);

            log.info("模型响应: {}", response.content());

            // 处理响应
            if (response.toolCalls() != null && !response.toolCalls().isEmpty()) {
                // 有工具调用
                handleToolCalls(response.toolCalls(), tools, agent);
            } else {
                // 没有工具调用，直接使用响应内容作为最终答案
                log.info("模型直接回答，没有工具调用");
                agent.getContext().markFinished(response.content());
            }
        }

        String finalAnswer = agent.getContext().getFinalAnswer();
        if (finalAnswer == null) {
            finalAnswer = "抱歉，我无法完成这个任务";
        }

        return ExecutionResult.success(
            finalAnswer,
            new ArrayList<>(),
            agent.getContext().getSteps()
        );
    }

    private String buildPrompt(Conversation conversation, List<Tool> tools) {
        StringBuilder prompt = new StringBuilder();

        // 如果没有工具，就直接回答
        if (tools.isEmpty()) {
            prompt.append("请直接回答用户的问题。\n\n");
            return prompt.toString();
        }

        prompt.append("你是一个智能助手，可以使用工具来帮助用户完成任务。\n\n");
        prompt.append("可用工具：\n");

        for (Tool tool : tools) {
            prompt.append("- ").append(tool.getName()).append(": ")
                .append(tool.getDescription()).append("\n");
        }

        prompt.append("\n如果你需要使用工具来回答问题，请使用工具调用功能。\n");
        prompt.append("如果你可以直接回答问题而不需要工具，请直接给出答案。\n\n");

        return prompt.toString();
    }

    private void handleToolCalls(List<ToolCall> toolCalls, List<Tool> tools, Agent agent) {
        for (ToolCall toolCall : toolCalls) {
            String toolName = toolCall.name();
            String arguments = toolCall.arguments();

            log.info("执行工具: {} 参数: {}", toolName, arguments);

            Tool tool = tools.stream()
                .filter(t -> t.getName().equals(toolName))
                .findFirst()
                .orElse(null);

            if (tool != null) {
                String result = toolExecutionService.execute(tool, arguments);
                log.info("工具执行结果: {}", result);

                agent.getContext().addStep(new ExecutionStep(
                    "使用工具 " + toolName,
                    toolName,
                    result
                ));

                agent.getContext().markFinished(result);
            } else {
                log.warn("工具不存在: {}", toolName);
                agent.getContext().markFinished("抱歉，我无法找到需要的工具");
            }
        }
    }

    private String extractFinalAnswer(String content) {
        Pattern pattern = Pattern.compile("Final Answer:\\s*(.+)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        Matcher matcher = pattern.matcher(content);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * 模型提供者端口接口
     */
    public interface ModelProviderPort {
        ModelResponse chat(List<Message> messages, List<ToolDefinition> tools);
        String getModelName();
    }

    /**
     * 模型响应记录
     */
    public record ModelResponse(String content, List<ToolCall> toolCalls, String finishReason) {}
}
