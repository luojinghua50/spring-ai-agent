package com.agent.interfaces.dto;

import com.agent.domain.model.agent.ExecutionStep;
import com.agent.domain.model.tool.ToolCall;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Agent响应DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AgentResponse {

    private String response;
    private String model;
    private List<ToolCallInfo> toolCalls;
    private List<StepInfo> steps;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ToolCallInfo {
        private String tool;
        private String input;
        private String output;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepInfo {
        private String thought;
        private String action;
        private String observation;
    }

    /**
     * 从应用层响应转换
     */
    public static AgentResponse from(com.agent.application.service.AgentResponse appResponse) {
        AgentResponse response = new AgentResponse();
        response.setResponse(appResponse.response());
        response.setModel(appResponse.model());

        // 转换工具调用
        List<ToolCallInfo> toolCallInfos = appResponse.toolCalls().stream()
            .map(tc -> new ToolCallInfo(tc.name(), tc.arguments(), null))
            .collect(Collectors.toList());
        response.setToolCalls(toolCallInfos);

        // 转换执行步骤
        List<StepInfo> stepInfos = appResponse.steps().stream()
            .map(s -> new StepInfo(s.thought(), s.action(), s.observation()))
            .collect(Collectors.toList());
        response.setSteps(stepInfos);

        return response;
    }
}
