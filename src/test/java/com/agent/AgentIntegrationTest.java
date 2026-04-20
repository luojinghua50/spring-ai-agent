package com.agent;

import com.agent.application.service.AgentApplicationService;
import com.agent.interfaces.dto.AgentRequest;
import com.agent.interfaces.dto.AgentResponse;
import com.agent.interfaces.rest.AgentController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

/**
 * Agent集成测试
 */
@SpringBootTest
class AgentIntegrationTest {

    @Autowired
    private AgentController agentController;

    @MockBean
    private AgentApplicationService agentApplicationService;

    @Test
    void testChatWithOpenAI() {
        // 准备测试数据
        AgentRequest request = new AgentRequest();
        request.setMessage("计算 100 + 200");
        request.setModel("openai");

        com.agent.application.service.AgentResponse mockResult =
            new com.agent.application.service.AgentResponse(
                "计算结果是 300",
                "openai",
                List.of(),
                List.of()
            );

        when(agentApplicationService.chat(anyString(), eq("openai"), any()))
            .thenReturn(mockResult);

        // 执行测试
        ResponseEntity<AgentResponse> response = agentController.chat(request);

        // 验证结果
        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());
        assertEquals("计算结果是 300", response.getBody().getResponse());
        assertEquals("openai", response.getBody().getModel());
    }

    @Test
    void testChatWithClaude() {
        AgentRequest request = new AgentRequest();
        request.setMessage("你好");
        request.setModel("claude");

        com.agent.application.service.AgentResponse mockResult =
            new com.agent.application.service.AgentResponse(
                "你好！我是Claude",
                "claude",
                List.of(),
                List.of()
            );

        when(agentApplicationService.chat(anyString(), eq("claude"), any()))
            .thenReturn(mockResult);

        ResponseEntity<AgentResponse> response = agentController.chat(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("你好！我是Claude", response.getBody().getResponse());
    }

    @Test
    void testChatWithQwen() {
        AgentRequest request = new AgentRequest();
        request.setMessage("测试千问");
        request.setModel("qwen");

        com.agent.application.service.AgentResponse mockResult =
            new com.agent.application.service.AgentResponse(
                "千问回复",
                "qwen",
                List.of(),
                List.of()
            );

        when(agentApplicationService.chat(anyString(), eq("qwen"), any()))
            .thenReturn(mockResult);

        ResponseEntity<AgentResponse> response = agentController.chat(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("千问回复", response.getBody().getResponse());
    }

    @Test
    void testChatWithDoubao() {
        AgentRequest request = new AgentRequest();
        request.setMessage("测试豆包");
        request.setModel("doubao");

        com.agent.application.service.AgentResponse mockResult =
            new com.agent.application.service.AgentResponse(
                "豆包回复",
                "doubao",
                List.of(),
                List.of()
            );

        when(agentApplicationService.chat(anyString(), eq("doubao"), any()))
            .thenReturn(mockResult);

        ResponseEntity<AgentResponse> response = agentController.chat(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("豆包回复", response.getBody().getResponse());
    }

    @Test
    void testHealthCheck() {
        ResponseEntity<String> response = agentController.health();

        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());
        assertEquals("OK", response.getBody());
    }
}
