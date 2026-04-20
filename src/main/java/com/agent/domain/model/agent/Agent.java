package com.agent.domain.model.agent;

import com.agent.domain.model.conversation.Conversation;
import com.agent.domain.model.tool.Tool;

import java.util.List;

/**
 * Agent聚合根
 * 封装智能体执行策略
 */
public class Agent {

    private final String modelName;
    private final ExecutionContext context;
    private final int maxIterations;

    public Agent(String modelName, int maxIterations) {
        if (modelName == null || modelName.isBlank()) {
            throw new IllegalArgumentException("Model name cannot be null or empty");
        }
        if (maxIterations <= 0) {
            throw new IllegalArgumentException("Max iterations must be positive");
        }
        this.modelName = modelName;
        this.maxIterations = maxIterations;
        this.context = new ExecutionContext();
    }

    public Agent(String modelName) {
        this(modelName, 5);
    }

    public String getModelName() {
        return modelName;
    }

    public ExecutionContext getContext() {
        return context;
    }

    public int getMaxIterations() {
        return maxIterations;
    }

    public boolean shouldContinue() {
        return !context.isFinished() && context.getCurrentIteration() < maxIterations;
    }

    public void reset() {
        context.reset();
    }
}
