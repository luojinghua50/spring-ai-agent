package com.agent.infrastructure.tool;

import com.agent.domain.model.tool.Tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.HashMap;
import java.util.Map;

/**
 * 外部 MCP 天气工具
 * 通过 MCP 协议调用外部独立的天气服务器
 *
 * 注意：此工具不应该注册到内部的 McpServer，避免循环调用
 */
@Slf4j
public class ExternalMcpWeatherTool extends Tool {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String externalMcpServerUrl;

    public ExternalMcpWeatherTool(String externalMcpServerUrl) {
        super(
            "get_weather",
            "查询指定城市的实时天气信息。返回温度、天气状况、湿度等详细信息。",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "city", Map.of(
                        "type", "string",
                        "description", "城市名称，例如：'北京'、'上海'、'厦门'、'深圳'"
                    )
                ),
                "required", new String[]{"city"}
            )
        );
        this.externalMcpServerUrl = externalMcpServerUrl;
        this.webClient = WebClient.builder()
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build();
        this.objectMapper = new ObjectMapper();

        log.info("初始化外部 MCP 天气工具 - 服务器地址: {}", externalMcpServerUrl);
    }

    @Override
    protected String doExecute(String arguments) {
        try {
            log.info("调用外部 MCP 服务器 - 地址: {}, 参数: {}", externalMcpServerUrl, arguments);

            // 解析参数
            Map<String, Object> args = parseArguments(arguments);

            // 构建 MCP 请求
            Map<String, Object> mcpRequest = new HashMap<>();
            mcpRequest.put("jsonrpc", "2.0");
            mcpRequest.put("id", System.currentTimeMillis());
            mcpRequest.put("method", "tools/call");

            Map<String, Object> params = new HashMap<>();
            params.put("name", "get_weather");
            params.put("arguments", args);
            mcpRequest.put("params", params);

            log.debug("外部 MCP 请求: {}", objectMapper.writeValueAsString(mcpRequest));

            // 发送请求到外部 MCP 服务器
            String response = webClient.post()
                .uri(externalMcpServerUrl)
                .bodyValue(mcpRequest)
                .retrieve()
                .bodyToMono(String.class)
                .block();

            log.debug("外部 MCP 响应: {}", response);

            // 解析响应
            return parseResponse(response);

        } catch (Exception e) {
            log.error("调用外部 MCP 服务器失败", e);
            return "查询天气失败: " + e.getMessage();
        }
    }

    private String parseResponse(String response) throws Exception {
        JsonNode root = objectMapper.readTree(response);

        // 检查是否有错误
        if (root.has("error")) {
            JsonNode error = root.get("error");
            String errorMessage = error.get("message").asText();
            log.error("外部 MCP 错误: {}", errorMessage);
            return "错误: " + errorMessage;
        }

        // 提取结果
        if (root.has("result")) {
            JsonNode result = root.get("result");

            // 如果结果是对象，尝试提取 content 字段
            if (result.has("content")) {
                JsonNode content = result.get("content");
                if (content.isArray() && content.size() > 0) {
                    return content.get(0).get("text").asText();
                }
                return content.asText();
            }

            // 否则返回整个结果
            return result.toString();
        }

        return response;
    }
}
