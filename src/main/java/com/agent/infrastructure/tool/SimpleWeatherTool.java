package com.agent.infrastructure.tool;

import com.agent.domain.model.tool.Tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Random;

/**
 * 简单的天气查询工具实现（模拟）
 * 直接返回模拟数据，不通过 MCP 调用
 */
public class SimpleWeatherTool extends Tool {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Random random = new Random();

    public SimpleWeatherTool() {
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
    }

    @Override
    protected String doExecute(String arguments) {
        try {
            JsonNode jsonNode = objectMapper.readTree(arguments);
            String city = jsonNode.get("city").asText();

            // 模拟天气数据
            int temperature = 15 + random.nextInt(20);
            String[] conditions = {"晴", "多云", "阴", "小雨"};
            String condition = conditions[random.nextInt(conditions.length)];
            int humidity = 40 + random.nextInt(40);

            return String.format("%s的天气：%s，温度%d°C，湿度%d%%", city, condition, temperature, humidity);
        } catch (Exception e) {
            return "查询天气失败：" + e.getMessage();
        }
    }
}
