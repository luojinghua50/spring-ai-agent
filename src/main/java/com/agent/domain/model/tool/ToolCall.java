package com.agent.domain.model.tool;

/**
 * 工具调用值对象
 */
public record ToolCall(String id, String name, String arguments) {

    public ToolCall {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ToolCall id cannot be null or empty");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("ToolCall name cannot be null or empty");
        }
        if (arguments == null) {
            arguments = "{}";
        }
    }
}
