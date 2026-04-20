package com.agent.infrastructure.adapter.model;

import com.agent.domain.model.conversation.Message;
import com.agent.domain.model.tool.ToolCall;
import com.agent.domain.model.tool.ToolDefinition;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Claude模型提供者适配器
 */
@Slf4j
public class ClaudeProviderAdapter implements ModelProviderAdapter {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String model;

    public ClaudeProviderAdapter(String apiKey, String baseUrl, String model) {
        this.webClient = WebClient.builder()
            .baseUrl(baseUrl)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader("x-api-key", apiKey)
            .defaultHeader("anthropic-version", "2023-06-01")
            .build();
        this.objectMapper = new ObjectMapper();
        this.model = model != null ? model : "claude-opus-4-20250514";
    }

    @Override
    public ModelResponse chat(List<Message> messages, List<ToolDefinition> tools) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("max_tokens", 4096);
            requestBody.put("messages", convertMessages(messages));

            if (tools != null && !tools.isEmpty()) {
                requestBody.put("tools", convertTools(tools));
            }

            log.debug("Claude请求体: {}", objectMapper.writeValueAsString(requestBody));

            String responseBody = webClient.post()
                .uri("/v1/messages")
                .bodyValue(requestBody)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                    clientResponse -> clientResponse.bodyToMono(String.class)
                        .map(body -> {
                            log.error("Claude API错误响应: {}", body);
                            return new RuntimeException("Claude API错误: " + body);
                        }))
                .bodyToMono(String.class)
                .block();

            log.debug("Claude响应体: {}", responseBody);
            return parseResponse(responseBody);
        } catch (Exception e) {
            log.error("Claude调用失败", e);
            return new ModelResponse("调用Claude失败: " + e.getMessage(), List.of(), "error");
        }
    }

    @Override
    public ModelResponse streamChat(List<Message> messages, List<ToolDefinition> tools) {
        return chat(messages, tools);
    }

    @Override
    public boolean supportsFunctionCalling() {
        return true;
    }

    @Override
    public String getModelName() {
        return "claude";
    }

    private List<Map<String, Object>> convertMessages(List<Message> messages) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Message msg : messages) {
            // 跳过 system 消息，Claude API 中 system 是单独的参数
            if ("system".equals(msg.role())) {
                continue;
            }

            Map<String, Object> message = new HashMap<>();
            message.put("role", msg.role());

            // Claude API 要求 content 可以是字符串或数组
            // 为了兼容性，我们使用字符串格式
            message.put("content", msg.content());

            result.add(message);
        }
        return result;
    }

    private List<Map<String, Object>> convertTools(List<ToolDefinition> tools) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ToolDefinition tool : tools) {
            Map<String, Object> toolMap = new HashMap<>();
            toolMap.put("name", tool.name());
            toolMap.put("description", tool.description());

            // tool.parameters() 已经是完整的 JSON Schema 结构
            // 包含 type, properties, required 等字段
            Map<String, Object> parameters = tool.parameters();

            // 直接使用 parameters 作为 input_schema
            // 如果 parameters 已经包含完整结构，直接使用
            // 否则包装成标准的 JSON Schema
            Map<String, Object> inputSchema;
            if (parameters.containsKey("type") && parameters.containsKey("properties")) {
                // 已经是完整的 schema，直接使用
                inputSchema = parameters;
            } else {
                // 需要包装
                inputSchema = new HashMap<>();
                inputSchema.put("type", "object");
                inputSchema.put("properties", parameters);
            }

            toolMap.put("input_schema", inputSchema);
            result.add(toolMap);
        }
        return result;
    }

    private ModelResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode content = root.path("content");

            StringBuilder textContent = new StringBuilder();
            List<ToolCall> toolCalls = new ArrayList<>();

            if (content.isArray()) {
                for (JsonNode block : content) {
                    String type = block.path("type").asText();
                    if ("text".equals(type)) {
                        textContent.append(block.path("text").asText());
                    } else if ("tool_use".equals(type)) {
                        String toolId = block.path("id").asText();
                        String toolName = block.path("name").asText();
                        JsonNode input = block.path("input");
                        toolCalls.add(new ToolCall(toolId, toolName, input.toString()));
                    }
                }
            }

            String finishReason = root.path("stop_reason").asText("stop");
            return new ModelResponse(textContent.toString(), toolCalls, finishReason);
        } catch (Exception e) {
            log.error("解析Claude响应失败", e);
            return new ModelResponse("解析响应失败: " + e.getMessage(), List.of(), "error");
        }
    }
}
