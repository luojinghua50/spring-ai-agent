package com.agent.domain.model.agent;

import com.agent.domain.model.tool.ToolCall;

import java.util.List;

/**
 * 执行结果值对象
 */
public record ExecutionResult(
    String response,
    List<ToolCall> toolCalls,
    List<ExecutionStep> steps,
    boolean success,
    String errorMessage
) {

    public static ExecutionResult success(String response, List<ToolCall> toolCalls, List<ExecutionStep> steps) {
        return new ExecutionResult(response, toolCalls, steps, true, null);
    }

    public static ExecutionResult failure(String errorMessage) {
        return new ExecutionResult(null, List.of(), List.of(), false, errorMessage);
    }
}
