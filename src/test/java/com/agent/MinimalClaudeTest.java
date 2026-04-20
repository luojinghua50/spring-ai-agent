package com.agent;

import com.agent.infrastructure.adapter.model.ClaudeProviderAdapter;
import com.agent.infrastructure.adapter.model.ModelProviderAdapter;
import com.agent.domain.model.conversation.Message;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 最小化的Claude API测试
 * 用于验证API调用格式
 */
public class MinimalClaudeTest {

    public static void main(String[] args) {
        System.out.println("========== 最小化Claude API测试 ==========\n");

        String apiKey = "VZA2UFS3-22UA-HZN4-E8F3-PBSR62V17B46";
        String baseUrl = "https://yunyi.rdzhvip.com/claude";
        String model = "claude-3-5-sonnet-20241022";

        System.out.println("配置:");
        System.out.println("  Base URL: " + baseUrl);
        System.out.println("  Model: " + model);
        System.out.println();

        // 测试1: 最简单的消息
        System.out.println("测试1: 单个用户消息");
        testSimpleMessage(apiKey, baseUrl, model);

        System.out.println("\n" + "=".repeat(50) + "\n");

        // 测试2: 打印请求体格式
        System.out.println("测试2: 请求体格式");
        printRequestFormat();
    }

    private static void testSimpleMessage(String apiKey, String baseUrl, String model) {
        try {
            ClaudeProviderAdapter adapter = new ClaudeProviderAdapter(apiKey, baseUrl, model);

            // 只发送一个简单的用户消息
            List<Message> messages = List.of(
                Message.userMessage("Hi")
            );

            System.out.println("发送消息: Hi");
            System.out.println("调用API...");

            ModelProviderAdapter.ModelResponse response = adapter.chat(messages, List.of());

            System.out.println("\n响应:");
            System.out.println("  完成原因: " + response.finishReason());
            System.out.println("  内容: " + response.content());

            if (!response.content().startsWith("调用Claude失败")) {
                System.out.println("\n✓ 测试成功！");
            } else {
                System.out.println("\n✗ 测试失败");
                System.out.println("错误: " + response.content());
            }

        } catch (Exception e) {
            System.err.println("\n✗ 异常:");
            e.printStackTrace();
        }
    }

    private static void printRequestFormat() {
        try {
            ObjectMapper mapper = new ObjectMapper();

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "claude-3-5-sonnet-20241022");
            requestBody.put("max_tokens", 1024);

            Map<String, String> message = new HashMap<>();
            message.put("role", "user");
            message.put("content", "Hello");

            requestBody.put("messages", List.of(message));

            String json = mapper.writerWithDefaultPrettyPrinter().writeValueAsString(requestBody);
            System.out.println("标准Claude API请求格式:");
            System.out.println(json);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
