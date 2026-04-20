package com.agent.infrastructure.adapter.model;

import com.agent.domain.model.conversation.Message;
import com.agent.domain.model.tool.ToolCall;
import com.agent.domain.model.tool.ToolDefinition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;

import java.util.ArrayList;
import java.util.List;

/**
 * OpenAI模型提供者适配器
 */
@Slf4j
public class OpenAIProviderAdapter implements ModelProviderAdapter {

    private final OpenAiChatModel chatModel;

    public OpenAIProviderAdapter(OpenAiChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @Override
    public ModelResponse chat(List<Message> messages, List<ToolDefinition> tools) {
        try {
            List<org.springframework.ai.chat.messages.Message> springMessages = convertMessages(messages);

            OpenAiChatOptions options = OpenAiChatOptions.builder()
                .withModel("gpt-4")
                .withTemperature(0.7f)
                .build();

            // TODO: 实现 Function Calling 支持
            // Spring AI 1.0.0-M1 的 Function Calling API 可能需要不同的实现方式

            Prompt prompt = new Prompt(springMessages, options);
            ChatResponse response = chatModel.call(prompt);

            String content = response.getResult().getOutput().getContent();
            List<ToolCall> toolCalls = extractToolCalls(response);

            return new ModelResponse(content, toolCalls, "stop");
        } catch (Exception e) {
            log.error("OpenAI调用失败", e);
            return new ModelResponse("调用OpenAI失败: " + e.getMessage(), List.of(), "error");
        }
    }

    @Override
    public ModelResponse streamChat(List<Message> messages, List<ToolDefinition> tools) {
        return chat(messages, tools);
    }

    @Override
    public boolean supportsFunctionCalling() {
        return true;
    }

    @Override
    public String getModelName() {
        return "openai";
    }

    private List<org.springframework.ai.chat.messages.Message> convertMessages(List<Message> messages) {
        List<org.springframework.ai.chat.messages.Message> result = new ArrayList<>();
        for (Message msg : messages) {
            if ("user".equals(msg.role())) {
                result.add(new UserMessage(msg.content()));
            } else if ("assistant".equals(msg.role())) {
                result.add(new AssistantMessage(msg.content()));
            }
        }
        return result;
    }

    private List<ToolCall> extractToolCalls(ChatResponse response) {
        // TODO: 从 ChatResponse 中提取工具调用
        // 当前版本暂不支持，返回空列表
        return List.of();
    }
}
