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
 * MCP 集成测试
 * 测试通过 MCP 协议调用天气工具
 */
@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
    "spring.ai.openai.api-key=sk-dummy-key-for-testing",
    "mcp.client.use-internal=true",  // 使用内部 MCP Server
    "mcp.weather.enabled=false"  // 默认使用模拟模式，避免依赖外部服务
})
class McpIntegrationTest {

    @Autowired
    private AgentApplicationService agentApplicationService;

    @Test
    void testWeatherQueryWithMockTool() {
        log.info("========== 测试天气查询（模拟模式）==========");

        String message = "今天厦门的天气怎么样？";
        String modelName = "claude";
        String conversationId = "test-weather-" + System.currentTimeMillis();

        log.info("提问: {}", message);

        AgentResponse response = agentApplicationService.chat(message, modelName, conversationId);

        log.info("========== 响应结果 ==========");
        log.info("模型: {}", response.model());
        log.info("响应: ", response.response());
        log.info("工具调用数: {}", response.toolCalls().size());
        log.info("执行步骤数: {}", response.steps().size());
        log.info("====================================");

        assertNotNull(response);
        assertNotNull(response.response());
        assertFalse(response.response().startsWith("执行失败"), "不应该执行失败: " + response.response());

        // 验证响应中包含天气相关信息
        assertTrue(
            response.response().contains("天气") || response.response().contains("温度"),
            "响应应该包含天气信息"
        );
    }

    @Test
    void testMultipleWeatherQueries() {
        log.info("========== 测试多个城市天气查询 ==========");

        String[] cities = {"北京", "上海", "深圳"};

        for (String city : cities) {
            String message = city + "的天气怎么样？";
            String conversationId = "test-multi-weather-" + System.currentTimeMillis();

            log.info("查询城市: {}", city);

            AgentResponse response = agentApplicationService.chat(message, "claude", conversationId);

            log.info("{} 天气: {}", city, response.response());

            assertNotNull(response.response());
            assertTrue(
                response.response().contains(city) || response.response().contains("天气"),
                "响应应该包含城市或天气信息"
            );
        }
    }

    @Test
    void testCalculatorTool() {
        log.info("========== 测试计算器工具 ==========");

        String message = "计算 123 + 456 等于多少？";
        String conversationId = "test-calculator-" + System.currentTimeMillis();

        log.info("提问: {}", message);

        AgentResponse response = agentApplicationService.chat(message, "claude", conversationId);

        log.info("响应: {}", response.response());

        assertNotNull(response.response());
        assertFalse(response.response().startsWith("执行失败"));
    }

    @Test
    void testNoToolNeeded() {
        log.info("========== 测试不需要工具的问题 ==========");

        String message = "你好，请介绍一下你自己";
        String conversationId = "test-no-tool-" + System.currentTimeMillis();

        log.info("提问: {}", message);

        AgentResponse response = agentApplicationService.chat(message, "claude", conversationId);

        log.info("响应: {}", response.response());

        assertNotNull(response.response());
        assertFalse(response.response().startsWith("执行失败"));
        assertTrue(response.response().contains("Claude") || response.response().contains("助手"));
    }
}
