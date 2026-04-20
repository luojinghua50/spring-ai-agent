package com.agent.infrastructure.adapter.model;

import com.agent.domain.model.conversation.Message;
import com.agent.domain.model.tool.ToolCall;
import com.agent.domain.model.tool.ToolDefinition;

import java.util.List;

/**
 * 模型提供者适配器接口
 * 基础设施层的适配器，用于适配不同的AI模型
 */
public interface ModelProviderAdapter {

    /**
     * 同步聊天调用
     */
    ModelResponse chat(List<Message> messages, List<ToolDefinition> tools);

    /**
     * 流式聊天调用
     */
    ModelResponse streamChat(List<Message> messages, List<ToolDefinition> tools);

    /**
     * 是否支持Function Calling
     */
    boolean supportsFunctionCalling();

    /**
     * 获取模型名称
     */
    String getModelName();

    /**
     * 模型响应记录
     */
    record ModelResponse(String content, List<ToolCall> toolCalls, String finishReason) {}
}
