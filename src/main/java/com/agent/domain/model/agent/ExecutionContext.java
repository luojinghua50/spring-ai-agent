package com.agent.domain.model.agent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 执行上下文实体
 * 记录Agent执行过程中的状态和步骤
 */
public class ExecutionContext {

    private final List<ExecutionStep> steps;
    private int currentIteration;
    private boolean finished;
    private String finalAnswer;

    public ExecutionContext() {
        this.steps = new ArrayList<>();
        this.currentIteration = 0;
        this.finished = false;
    }

    public void addStep(ExecutionStep step) {
        steps.add(step);
    }

    public void incrementIteration() {
        currentIteration++;
    }

    public void markFinished(String finalAnswer) {
        this.finished = true;
        this.finalAnswer = finalAnswer;
    }

    public List<ExecutionStep> getSteps() {
        return Collections.unmodifiableList(steps);
    }

    public int getCurrentIteration() {
        return currentIteration;
    }

    public boolean isFinished() {
        return finished;
    }

    public String getFinalAnswer() {
        return finalAnswer;
    }

    public void reset() {
        steps.clear();
        currentIteration = 0;
        finished = false;
        finalAnswer = null;
    }
}
