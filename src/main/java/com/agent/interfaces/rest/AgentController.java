package com.agent.interfaces.rest;

import com.agent.application.service.AgentApplicationService;
import com.agent.interfaces.dto.AgentRequest;
import com.agent.interfaces.dto.AgentResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Agent REST API控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentApplicationService agentApplicationService;

    public AgentController(AgentApplicationService agentApplicationService) {
        this.agentApplicationService = agentApplicationService;
    }

    /**
     * 聊天接口
     */
    @PostMapping("/chat")
    public ResponseEntity<AgentResponse> chat(@Valid @RequestBody AgentRequest request) {
        log.info("收到请求: message={}, model={}", request.getMessage(), request.getModel());

        try {
            com.agent.application.service.AgentResponse appResponse = agentApplicationService.chat(
                request.getMessage(),
                request.getModel(),
                request.getConversationId()
            );

            AgentResponse response = AgentResponse.from(appResponse);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("处理请求失败", e);
            AgentResponse errorResponse = new AgentResponse();
            errorResponse.setResponse("处理请求失败: " + e.getMessage());
            errorResponse.setModel(request.getModel());
            return ResponseEntity.status(500).body(errorResponse);
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }
}
