package com.agent;

import com.agent.application.service.AgentApplicationService;
import com.agent.application.service.AgentResponse;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Claude真实调用集成测试
 * 这个测试会真实调用Claude API
 */
@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@TestPropertySource(properties = {
    "spring.ai.openai.api-key=sk-dummy-key-for-testing"
})
class ClaudeRealIntegrationTest {

    @Autowired
    private AgentApplicationService agentApplicationService;

    @Test
    void testRealClaudeCall() {
        log.info("========== 开始测试真实Claude调用 ==========");

        try {
            // 准备测试数据
//            String message = "你好，请用一句话介绍你自己";
            String message = "你好，今天厦门的天气如何？";
            String modelName = "claude";
            String conversationId = "test-conversation-" + System.currentTimeMillis();

            log.info("测试参数 - 消息: {}, 模型: {}, 对话ID: {}", message, modelName, conversationId);

            // 执行真实调用
            AgentResponse response = agentApplicationService.chat(message, modelName, conversationId);

            // 打印结果
            log.info("========== Claude响应结果 ==========");
            log.info("模型: {}", response.model());
            log.info("响应内容: {}", response.response());
            log.info("工具调用数量: {}", response.toolCalls().size());
            log.info("执行步骤数量: {}", response.steps().size());
            log.info("====================================");

            // 验证结果
            assertNotNull(response, "响应不应为null");
            assertNotNull(response.response(), "响应内容不应为null");
            assertFalse(response.response().isEmpty(), "响应内容不应为空");
            assertFalse(response.response().startsWith("执行失败"), "不应该执行失败: " + response.response());
            assertEquals("claude", response.model(), "模型名称应该是claude");

            log.info("========== 测试通过 ==========");
        } catch (Exception e) {
            log.error("========== 测试失败 ==========", e);
            e.printStackTrace();
            fail("测试执行失败: " + e.getMessage());
        }
    }

    @Test
    void testClaudeWithSimpleQuestion() {
        log.info("========== 测试Claude简单问答 ==========");

        String message = "1+1等于几？";
        String modelName = "claude";
        String conversationId = "test-simple-" + System.currentTimeMillis();

        log.info("提问: {}", message);

        AgentResponse response = agentApplicationService.chat(message, modelName, conversationId);

        log.info("Claude回答: {}", response.response());

        assertNotNull(response);
        assertNotNull(response.response());
        assertFalse(response.response().startsWith("执行失败"), "不应该执行失败: " + response.response());
    }
}
