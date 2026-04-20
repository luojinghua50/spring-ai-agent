package com.agent.interfaces.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Agent请求DTO
 */
@Data
public class AgentRequest {

    @NotBlank(message = "消息不能为空")
    private String message;

    private String model = "openai";

    private String conversationId;
}
