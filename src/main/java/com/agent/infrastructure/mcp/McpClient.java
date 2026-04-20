package com.agent.infrastructure.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.HashMap;
import java.util.Map;

/**
 * MCP (Model Context Protocol) 客户端
 * 用于调用 MCP 服务器提供的工具
 *
 * 支持两种模式：
 * 1. 内部模式：调用本地 McpServer（默认）
 * 2. 外部模式：调用远程 MCP 服务器
 */
@Slf4j
@Component
public class McpClient {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final boolean useInternalServer;
    private String internalServerUrl;

    public McpClient(
            @Value("${mcp.client.use-internal:true}") boolean useInternalServer,
            @Value("${server.port:8080}") int serverPort) {
        this.webClient = WebClient.builder()
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .build();
        this.objectMapper = new ObjectMapper();
        this.useInternalServer = useInternalServer;
        this.internalServerUrl = "http://localhost:" + serverPort + "/mcp";

        log.info("MCP客户端初始化 - 使用内部服务器: {}, 地址: {}", useInternalServer, internalServerUrl);
    }

    /**
     * 设置实际的服务器端口（用于 RANDOM_PORT 模式）
     */
    public void setActualPort(int port) {
        this.internalServerUrl = "http://localhost:" + port + "/mcp";
        log.info("MCP客户端更新端口: {}", internalServerUrl);
    }

    /**
     * 调用 MCP 工具
     *
     * @param serverUrl MCP 服务器地址（如果使用内部服务器则忽略）
     * @param toolName  工具名称
     * @param arguments 工具参数
     * @return 工具执行结果
     */
    public String callTool(String serverUrl, String toolName, Map<String, Object> arguments) {
        // 如果使用内部服务器，覆盖 serverUrl
        String targetUrl = useInternalServer ? internalServerUrl : serverUrl;

        try {
            log.info("调用MCP工具 - 服务器: {}, 工具: {}, 参数: {}", targetUrl, toolName, arguments);

            // 构建 MCP 请求
            Map<String, Object> request = new HashMap<>();
            request.put("jsonrpc", "2.0");
            request.put("id", System.currentTimeMillis());
            request.put("method", "tools/call");

            Map<String, Object> params = new HashMap<>();
            params.put("name", toolName);
            params.put("arguments", arguments);
            request.put("params", params);

            log.debug("MCP请求: {}", objectMapper.writeValueAsString(request));

            // 发送请求
            String response = webClient.post()
                .uri(targetUrl)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class)
                .block();

            log.debug("MCP响应: {}", response);

            // 解析响应
            return parseResponse(response);

        } catch (Exception e) {
            log.error("MCP工具调用失败", e);
            return "MCP调用失败: " + e.getMessage();
        }
    }

    /**
     * 列出 MCP 服务器提供的所有工具
     */
    public String listTools(String serverUrl) {
        String targetUrl = useInternalServer ? internalServerUrl : serverUrl;

        try {
            Map<String, Object> request = new HashMap<>();
            request.put("jsonrpc", "2.0");
            request.put("id", System.currentTimeMillis());
            request.put("method", "tools/list");

            String response = webClient.post()
                .uri(targetUrl)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(String.class)
                .block();

            return response;

        } catch (Exception e) {
            log.error("获取MCP工具列表失败", e);
            return null;
        }
    }

    private String parseResponse(String response) throws Exception {
        JsonNode root = objectMapper.readTree(response);

        // 检查是否有错误
        if (root.has("error")) {
            JsonNode error = root.get("error");
            String errorMessage = error.get("message").asText();
            log.error("MCP错误: {}", errorMessage);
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
