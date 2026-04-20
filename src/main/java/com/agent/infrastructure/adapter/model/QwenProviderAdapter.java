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
 * 千问模型提供者适配器
 */
@Slf4j
public class QwenProviderAdapter implements ModelProviderAdapter {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String model;

    public QwenProviderAdapter(String apiKey, String model) {
        this.webClient = WebClient.builder()
            .baseUrl("https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation")
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader("Authorization", "Bearer " + apiKey)
            .build();
        this.objectMapper = new ObjectMapper();
        this.model = model != null ? model : "qwen-max";
    }

    @Override
    public ModelResponse chat(List<Message> messages, List<ToolDefinition> tools) {
        try {
            Map<String, Object> input = new HashMap<>();
            input.put("messages", convertMessages(messages));

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("result_format", "message");

            if (tools != null && !tools.isEmpty()) {
                parameters.put("tools", convertTools(tools));
            }

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("input", input);
            requestBody.put("parameters", parameters);

            String responseBody = webClient.post()
                .uri("/generation")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

            return parseResponse(responseBody);
        } catch (Exception e) {
            log.error("千问调用失败", e);
            return new ModelResponse("调用千问失败: " + e.getMessage(), List.of(), "error");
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
        return "qwen";
    }

    private List<Map<String, String>> convertMessages(List<Message> messages) {
        List<Map<String, String>> result = new ArrayList<>();
        for (Message msg : messages) {
            Map<String, String> message = new HashMap<>();
            message.put("role", msg.role());
            message.put("content", msg.content());
            result.add(message);
        }
        return result;
    }

    private List<Map<String, Object>> convertTools(List<ToolDefinition> tools) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ToolDefinition tool : tools) {
            Map<String, Object> function = new HashMap<>();
            function.put("name", tool.name());
            function.put("description", tool.description());

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("type", "object");
            parameters.put("properties", tool.parameters());
            // Extract required fields from parameters if they exist
            if (tool.parameters().containsKey("required")) {
                parameters.put("required", tool.parameters().get("required"));
            }
            function.put("parameters", parameters);

            Map<String, Object> toolMap = new HashMap<>();
            toolMap.put("type", "function");
            toolMap.put("function", function);
            result.add(toolMap);
        }
        return result;
    }

    private ModelResponse parseResponse(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode output = root.path("output");
            JsonNode choice = output.path("choices").get(0);
            JsonNode message = choice.path("message");

            String content = message.path("content").asText("");
            String finishReason = choice.path("finish_reason").asText("stop");

            List<ToolCall> toolCalls = new ArrayList<>();
            JsonNode toolCallsNode = message.path("tool_calls");

            if (toolCallsNode.isArray()) {
                for (JsonNode toolCallNode : toolCallsNode) {
                    String id = toolCallNode.path("id").asText();
                    JsonNode function = toolCallNode.path("function");
                    String name = function.path("name").asText();
                    String arguments = function.path("arguments").toString();

                    toolCalls.add(new ToolCall(id, name, arguments));
                }
            }

            return new ModelResponse(content, toolCalls, finishReason);
        } catch (Exception e) {
            log.error("解析千问响应失败", e);
            return new ModelResponse("解析响应失败: " + e.getMessage(), List.of(), "error");
        }
    }
}
