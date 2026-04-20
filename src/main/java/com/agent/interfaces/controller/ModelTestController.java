package com.agent.interfaces.controller;

import com.agent.infrastructure.adapter.model.ModelProviderAdapter;
import com.agent.infrastructure.adapter.model.ModelProviderFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 模型测试控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/model")
@RequiredArgsConstructor
public class ModelTestController {

    private final ModelProviderFactory modelProviderFactory;

    /**
     * 获取所有可用的模型
     */
    @GetMapping("/available")
    public Map<String, Object> getAvailableModels() {
        List<String> models = modelProviderFactory.getAvailableModels();
        Map<String, Object> result = new HashMap<>();
        result.put("models", models);
        result.put("count", models.size());
        return result;
    }

    /**
     * 测试指定模型
     */
    @PostMapping("/test/{modelName}")
    public Map<String, Object> testModel(
            @PathVariable String modelName,
            @RequestBody Map<String, String> request) {

        String message = request.getOrDefault("message", "你好，请介绍一下你自己");

        try {
            log.info("测试模型: {}, 消息: {}", modelName, message);
            ModelProviderAdapter.ModelResponse response = modelProviderFactory.testModel(modelName, message);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("model", modelName);
            result.put("content", response.content());
            result.put("finishReason", response.finishReason());
            result.put("toolCalls", response.toolCalls());

            return result;
        } catch (Exception e) {
            log.error("测试模型失败: {}", modelName, e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("model", modelName);
            result.put("error", e.getMessage());
            return result;
        }
    }

    /**
     * 批量测试所有模型
     */
    @PostMapping("/test-all")
    public Map<String, Object> testAllModels(@RequestBody Map<String, String> request) {
        String message = request.getOrDefault("message", "你好");
        List<String> models = modelProviderFactory.getAvailableModels();

        Map<String, Object> results = new HashMap<>();
        for (String model : models) {
            try {
                ModelProviderAdapter.ModelResponse response = modelProviderFactory.testModel(model, message);
                Map<String, Object> modelResult = new HashMap<>();
                modelResult.put("success", true);
                modelResult.put("content", response.content());
                modelResult.put("finishReason", response.finishReason());
                results.put(model, modelResult);
            } catch (Exception e) {
                Map<String, Object> modelResult = new HashMap<>();
                modelResult.put("success", false);
                modelResult.put("error", e.getMessage());
                results.put(model, modelResult);
            }
        }

        return results;
    }
}
