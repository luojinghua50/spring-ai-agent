package com.agent.interfaces.controller;

import com.agent.infrastructure.adapter.model.ClaudeProviderAdapter;
import com.agent.infrastructure.adapter.model.ModelProviderAdapter;
import com.agent.infrastructure.adapter.model.ModelProviderFactory;
import com.agent.domain.model.conversation.Message;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 调试控制器 - 用于测试模型调用
 */
@Slf4j
@RestController
@RequestMapping("/api/debug")
@RequiredArgsConstructor
public class DebugController {

    private final ModelProviderFactory modelProviderFactory;

    /**
     * 直接测试Claude API调用
     */
    @GetMapping("/test-claude")
    public Map<String, Object> testClaude(@RequestParam(defaultValue = "你好") String message) {
        log.info("========== 开始测试Claude API ==========");
        log.info("测试消息: {}", message);

        Map<String, Object> result = new HashMap<>();
        result.put("message", message);
        result.put("timestamp", System.currentTimeMillis());

        try {
            // 获取Claude提供者
            log.info("获取Claude模型提供者...");
            ModelProviderAdapter claude = modelProviderFactory.getProvider("claude");
            log.info("Claude提供者获取成功: {}", claude.getClass().getName());

            // 准备消息
            List<Message> messages = List.of(Message.userMessage(message));
            log.info("准备调用Claude API...");

            // 调用API
            long startTime = System.currentTimeMillis();
            ModelProviderAdapter.ModelResponse response = claude.chat(messages, List.of());
            long duration = System.currentTimeMillis() - startTime;

            log.info("Claude API调用完成，耗时: {}ms", duration);
            log.info("响应内容: {}", response.content());
            log.info("完成原因: {}", response.finishReason());

            result.put("success", true);
            result.put("duration", duration);
            result.put("response", response.content());
            result.put("finishReason", response.finishReason());
            result.put("toolCalls", response.toolCalls().size());

            log.info("========== 测试成功 ==========");

        } catch (Exception e) {
            log.error("========== 测试失败 ==========", e);
            log.error("异常类型: {}", e.getClass().getName());
            log.error("异常消息: {}", e.getMessage());
            e.printStackTrace();

            result.put("success", false);
            result.put("error", e.getMessage());
            result.put("errorType", e.getClass().getName());
        }

        return result;
    }

    /**
     * 测试所有可用模型
     */
    @GetMapping("/test-all")
    public Map<String, Object> testAllModels(@RequestParam(defaultValue = "你好") String message) {
        log.info("========== 测试所有模型 ==========");

        Map<String, Object> results = new HashMap<>();
        List<String> models = modelProviderFactory.getAvailableModels();

        log.info("可用模型: {}", models);
        results.put("availableModels", models);

        Map<String, Object> modelResults = new HashMap<>();
        for (String model : models) {
            log.info("测试模型: {}", model);
            try {
                ModelProviderAdapter provider = modelProviderFactory.getProvider(model);
                List<Message> messages = List.of(Message.userMessage(message));

                long startTime = System.currentTimeMillis();
                ModelProviderAdapter.ModelResponse response = provider.chat(messages, List.of());
                long duration = System.currentTimeMillis() - startTime;

                Map<String, Object> modelResult = new HashMap<>();
                modelResult.put("success", true);
                modelResult.put("duration", duration);
                modelResult.put("response", response.content());
                modelResult.put("finishReason", response.finishReason());

                modelResults.put(model, modelResult);
                log.info("模型 {} 测试成功", model);

            } catch (Exception e) {
                log.error("模型 {} 测试失败", model, e);
                Map<String, Object> modelResult = new HashMap<>();
                modelResult.put("success", false);
                modelResult.put("error", e.getMessage());
                modelResults.put(model, modelResult);
            }
        }

        results.put("results", modelResults);
        return results;
    }

    /**
     * 获取配置信息
     */
    @GetMapping("/config")
    public Map<String, Object> getConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put("availableModels", modelProviderFactory.getAvailableModels());
        return config;
    }
}
