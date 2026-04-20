package com.agent.interfaces.rest;

import com.agent.application.service.ConfigApplicationService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 模型配置管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/config")
public class ConfigController {

    private final ConfigApplicationService configApplicationService;

    public ConfigController(ConfigApplicationService configApplicationService) {
        this.configApplicationService = configApplicationService;
    }

    @PostMapping("/claude-code/api-key")
    public ResponseEntity<Map<String, String>> setClaudeCodeApiKey(@RequestBody ApiKeyRequest request) {
        log.info("收到Claude Code API密钥配置请求");

        if (request.getApiKey() == null || request.getApiKey().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", "API密钥不能为空"));
        }

        configApplicationService.updateApiKey("claude-code", request.getApiKey());

        return ResponseEntity.ok(Map.of("status", "success", "message", "Claude Code API密钥已更新"));
    }

    @PostMapping("/claude-code/base-url")
    public ResponseEntity<Map<String, String>> setClaudeCodeBaseUrl(@RequestBody BaseUrlRequest request) {
        log.info("收到Claude Code Base URL配置请求: {}", request.getBaseUrl());

        if (request.getBaseUrl() == null || request.getBaseUrl().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", "Base URL不能为空"));
        }

        configApplicationService.updateBaseUrl("claude-code", request.getBaseUrl());

        return ResponseEntity.ok(Map.of(
            "status", "success",
            "message", "Claude Code Base URL已更新",
            "baseUrl", request.getBaseUrl()
        ));
    }

    @PostMapping("/claude-code/model")
    public ResponseEntity<Map<String, String>> setClaudeCodeModel(@RequestBody ModelRequest request) {
        log.info("收到Claude Code模型配置请求: {}", request.getModel());

        if (request.getModel() == null || request.getModel().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("status", "error", "message", "模型名称不能为空"));
        }

        configApplicationService.updateModel("claude-code", request.getModel());

        return ResponseEntity.ok(Map.of(
            "status", "success",
            "message", "Claude Code模型已更新",
            "model", request.getModel()
        ));
    }

    @PostMapping("/claude-code/batch")
    public ResponseEntity<Map<String, String>> batchConfigClaudeCode(@RequestBody ClaudeCodeConfig config) {
        log.info("收到Claude Code批量配置请求");

        if (config.getApiKey() != null && !config.getApiKey().isEmpty()) {
            configApplicationService.updateApiKey("claude-code", config.getApiKey());
        }

        if (config.getBaseUrl() != null && !config.getBaseUrl().isEmpty()) {
            configApplicationService.updateBaseUrl("claude-code", config.getBaseUrl());
        }

        if (config.getModel() != null && !config.getModel().isEmpty()) {
            configApplicationService.updateModel("claude-code", config.getModel());
        }

        return ResponseEntity.ok(Map.of("status", "success", "message", "Claude Code配置已更新"));
    }

    @GetMapping("/claude-code")
    public ResponseEntity<Map<String, String>> getClaudeCodeConfig() {
        var config = configApplicationService.getConfig("claude-code");
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        if (config != null) {
            response.put("model", config.model());
            response.put("baseUrl", config.baseUrl());
        }
        return ResponseEntity.ok(response);
    }

    @Data
    public static class ApiKeyRequest {
        private String apiKey;
    }

    @Data
    public static class BaseUrlRequest {
        private String baseUrl;
    }

    @Data
    public static class ModelRequest {
        private String model;
    }

    @Data
    public static class ClaudeCodeConfig {
        private String apiKey;
        private String baseUrl;
        private String model;
    }
}
