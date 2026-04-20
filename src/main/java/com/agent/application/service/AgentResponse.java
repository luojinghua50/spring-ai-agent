package com.agent.application.service;

import com.agent.domain.model.agent.ExecutionStep;
import com.agent.domain.model.tool.ToolCall;

import java.util.List;

/**
 * Agent响应DTO
 */
public record AgentResponse(
    String response,
    String model,
    List<ToolCall> toolCalls,
    List<ExecutionStep> steps
) {
}
