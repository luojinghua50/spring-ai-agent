package com.agent.domain.model.tool;

import java.util.Map;

/**
 * 工具定义值对象
 */
public record ToolDefinition(String name, String description, Map<String, Object> parameters) {

    public ToolDefinition {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tool name cannot be null or empty");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Tool description cannot be null or empty");
        }
        if (parameters == null) {
            parameters = Map.of();
        }
    }
}
