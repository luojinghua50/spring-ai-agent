package com.agent.infrastructure.tool;

import com.agent.domain.model.tool.Tool;
import com.agent.infrastructure.mcp.McpClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

/**
 * 基于 MCP 的天气查询工具
 * 通过 MCP 协议调用真实的天气 API
 */
@Slf4j
public class McpWeatherTool extends Tool {

    private final McpClient mcpClient;
    private final ObjectMapper objectMapper;
    private final String mcpServerUrl;

    public McpWeatherTool(McpClient mcpClient, String mcpServerUrl) {
        super(
            "get_weather",
            "查询指定城市的实时天气信息。返回温度、天气状况、湿度等详细信息。",
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "city", Map.of(
                        "type", "string",
                        "description", "城市名称，例如：'北京'、'上海'、'厦门'、'深圳'"
                    ),
                    "unit", Map.of(
                        "type", "string",
                        "description", "温度单位，可选值：'celsius'（摄氏度）或 'fahrenheit'（华氏度），默认为摄氏度",
                        "enum", new String[]{"celsius", "fahrenheit"}
                    )
                ),
                "required", new String[]{"city"}
            )
        );
        this.mcpClient = mcpClient;
        this.objectMapper = new ObjectMapper();
        this.mcpServerUrl = mcpServerUrl;
    }

    @Override
    protected String doExecute(String arguments) {
        try {
            log.info("执行MCP天气查询 - 参数: {}", arguments);

            // 解析参数
            Map<String, Object> args = parseArguments(arguments);
            String city = (String) args.get("city");
            String unit = (String) args.getOrDefault("unit", "celsius");

            log.info("查询城市: {}, 温度单位: {}", city, unit);

            // 通过 MCP 调用天气工具
            String result = mcpClient.callTool(mcpServerUrl, "get_weather", args);

            log.info("MCP天气查询结果: {}", result);
            return result;

        } catch (Exception e) {
            log.error("MCP天气查询失败", e);
            return "查询天气失败: " + e.getMessage();
        }
    }
}
