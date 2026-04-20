package com.agent.domain.model.agent;

/**
 * 执行步骤值对象
 * 记录Agent执行过程中的思考、行动和观察
 */
public record ExecutionStep(String thought, String action, String observation) {

    public ExecutionStep {
        if (thought == null) {
            thought = "";
        }
        if (action == null) {
            action = "";
        }
        if (observation == null) {
            observation = "";
        }
    }
}
