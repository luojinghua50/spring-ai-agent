package com.agent;

import com.agent.infrastructure.adapter.model.ClaudeProviderAdapter;
import com.agent.infrastructure.adapter.model.ModelProviderAdapter;
import com.agent.domain.model.conversation.Message;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * Claude API直接测试工具
 * 用于快速验证Claude API是否可以正常调用
 */
@Slf4j
public class ClaudeDirectTest {

    public static void main(String[] args) {
        System.out.println("========== 开始测试Claude API ==========");

        try {
            // 创建Claude适配器
            String apiKey = "VZA2UFS3-22UA-HZN4-E8F3-PBSR62V17B46";
            String baseUrl = "https://yunyi.rdzhvip.com/claude";
            String model = "claude-3-5-sonnet-20241022";

            System.out.println("配置信息:");
            System.out.println("  API Key: " + apiKey.substring(0, 10) + "...");
            System.out.println("  Base URL: " + baseUrl);
            System.out.println("  Model: " + model);
            System.out.println();

            ClaudeProviderAdapter adapter = new ClaudeProviderAdapter(apiKey, baseUrl, model);

            // 准备测试消息
            List<Message> messages = List.of(
                Message.userMessage("你好，请用一句话介绍你自己")
            );

            System.out.println("发送消息: " + messages.get(0).content());
            System.out.println("正在调用Claude API...");
            System.out.println();

            // 调用API
            long startTime = System.currentTimeMillis();
            ModelProviderAdapter.ModelResponse response = adapter.chat(messages, List.of());
            long endTime = System.currentTimeMillis();

            // 打印结果
            System.out.println("========== Claude响应 ==========");
            System.out.println("耗时: " + (endTime - startTime) + "ms");
            System.out.println("完成原因: " + response.finishReason());
            System.out.println("工具调用数: " + response.toolCalls().size());
            System.out.println();
            System.out.println("响应内容:");
            System.out.println(response.content());
            System.out.println("================================");

            if (response.content() != null && !response.content().isEmpty()
                && !response.content().startsWith("调用Claude失败")) {
                System.out.println();
                System.out.println("✓ 测试成功！Claude API调用正常");
            } else {
                System.out.println();
                System.out.println("✗ 测试失败！请检查错误信息");
            }

        } catch (Exception e) {
            System.err.println("========== 测试失败 ==========");
            System.err.println("异常类型: " + e.getClass().getName());
            System.err.println("异常消息: " + e.getMessage());
            System.err.println();
            System.err.println("完整堆栈:");
            e.printStackTrace();
        }
    }
}
