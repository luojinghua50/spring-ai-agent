package com.agent.infrastructure.mcp;

import com.agent.domain.model.tool.Tool;
import com.agent.domain.repository.ToolRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP Server
 * 管理所有工具，接收 MCP 客户端的请求并执行工具调用
 */
@Slf4j
@RestController
@RequestMapping("/mcp")
public class McpServer {

    private final ToolRepository toolRepository;
    private final ObjectMapper objectMapper;

    public McpServer(ToolRepository toolRepository) {
        this.toolRepository = toolRepository;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * MCP 协议主入口
     * 处理 JSON-RPC 2.0 请求
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> handleMcpRequest(@RequestBody Map<String, Object> request) {
        try {
            String method = (String) request.get("method");
            Object id = request.get("id");

            log.info("收到MCP请求 - 方法: {}, ID: {}", method, id);

            Map<String, Object> response = new HashMap<>();
            response.put("jsonrpc", "2.0");
            response.put("id", id);

            switch (method) {
                case "tools/list":
                    response.put("result", handleToolsList());
                    break;

                case "tools/call":
                    Map<String, Object> params = (Map<String, Object>) request.get("params");
                    response.put("result", handleToolCall(params));
                    break;

                default:
                    response.put("error", createError(-32601, "未知方法: " + method));
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("处理MCP请求失败", e);
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("jsonrpc", "2.0");
            errorResponse.put("id", request.get("id"));
            errorResponse.put("error", createError(-32000, "服务器错误: " + e.getMessage()));
            return ResponseEntity.ok(errorResponse);
        }
    }

    /**
     * 处理 tools/list 请求
     * 返回所有可用的工具列表
     */
    private Map<String, Object> handleToolsList() {
        log.info("处理 tools/list 请求");

        List<Tool> allTools = toolRepository.findAll();
        log.info("找到 {} 个工具", allTools.size());

        List<Map<String, Object>> tools = allTools.stream()
            .map(this::convertToolToMcpFormat)
            .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("tools", tools);

        return result;
    }

    /**
     * 处理 tools/call 请求
     * 执行指定的工具
     */
    private Map<String, Object> handleToolCall(Map<String, Object> params) {
        try {
            String toolName = (String) params.get("name");
            Map<String, Object> arguments = (Map<String, Object>) params.get("arguments");

            log.info("执行工具调用 - 工具: {}, 参数: {}", toolName, arguments);

            // 查找工具
            Optional<Tool> toolOpt = toolRepository.findByName(toolName);

            if (toolOpt.isEmpty()) {
                log.warn("工具不存在: {}", toolName);
                throw new RuntimeException("工具不存在: " + toolName);
            }

            Tool tool = toolOpt.get();

            // 将参数转换为 JSON 字符串
            String argumentsJson = objectMapper.writeValueAsString(arguments);

            // 执行工具
            log.info("开始执行工具: {}", toolName);
            String result = tool.execute(argumentsJson);
            log.info("工具执行完成 - 结果: {}", result);

            // 构建响应
            Map<String, Object> content = new HashMap<>();
            content.put("type", "text");
            content.put("text", result);

            Map<String, Object> response = new HashMap<>();
            response.put("content", List.of(content));

            return response;

        } catch (Exception e) {
            log.error("工具调用失败", e);
            throw new RuntimeException("工具调用失败: " + e.getMessage());
        }
    }

    /**
     * 将工具转换为 MCP 格式
     */
    private Map<String, Object> convertToolToMcpFormat(Tool tool) {
        Map<String, Object> mcpTool = new HashMap<>();
        mcpTool.put("name", tool.getName());
        mcpTool.put("description", tool.getDescription());
        mcpTool.put("inputSchema", tool.getParameters());

        return mcpTool;
    }

    /**
     * 创建错误对象
     */
    private Map<String, Object> createError(int code, String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("code", code);
        error.put("message", message);
        return error;
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "ok");
        health.put("service", "MCP Server");
        health.put("tools", toolRepository.findAll().size());

        return ResponseEntity.ok(health);
    }

    /**
     * 获取工具列表（简化版）
     */
    @GetMapping("/tools")
    public ResponseEntity<List<Map<String, String>>> getTools() {
        List<Map<String, String>> tools = toolRepository.findAll().stream()
            .map(tool -> {
                Map<String, String> info = new HashMap<>();
                info.put("name", tool.getName());
                info.put("description", tool.getDescription());
                return info;
            })
            .collect(Collectors.toList());

        return ResponseEntity.ok(tools);
    }
}
