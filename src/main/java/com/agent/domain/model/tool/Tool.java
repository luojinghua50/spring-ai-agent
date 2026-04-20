package com.agent.domain.model.tool;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

/**
 * 工具聚合根
 * 封装工具定义和执行逻辑
 */
public abstract class Tool {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final String name;
    private final String description;
    private final Map<String, Object> parameters;

    protected Tool(String name, String description, Map<String, Object> parameters) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Tool name cannot be null or empty");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Tool description cannot be null or empty");
        }
        this.name = name;
        this.description = description;
        this.parameters = parameters != null ? parameters : Map.of();
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public ToolDefinition toDefinition() {
        return new ToolDefinition(name, description, parameters);
    }

    /**
     * 执行工具（模板方法）
     * 自动进行参数验证，然后调用具体实现
     */
    public final String execute(String arguments) {
        validateArguments(arguments);
        return doExecute(arguments);
    }

    /**
     * 具体的工具执行逻辑，由子类实现
     */
    protected abstract String doExecute(String arguments);

    protected void validateArguments(String arguments) {
        if (arguments == null || arguments.isBlank()) {
            throw new IllegalArgumentException("Tool arguments cannot be null or empty");
        }
        try {
            objectMapper.readValue(arguments, Map.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid JSON arguments: " + e.getMessage());
        }
    }

    protected Map<String, Object> parseArguments(String arguments) {
        try {
            return objectMapper.readValue(arguments, Map.class);
        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to parse arguments: " + e.getMessage());
        }
    }
}
