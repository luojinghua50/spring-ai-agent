package com.agent.infrastructure.tool;

import com.agent.domain.model.tool.Tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

/**
 * 外部天气查询工具
 * 直接调用外部天气 API，不通过 MCP 协议
 */
@Slf4j
public class ExternalWeatherTool extends Tool {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String apiUrl;

    public ExternalWeatherTool(String apiKey, String apiUrl) {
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
        this.apiKey = apiKey;
        this.apiUrl = apiUrl;
        this.webClient = WebClient.builder().build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    protected String doExecute(String arguments) {
        try {
            JsonNode jsonNode = objectMapper.readTree(arguments);
            String city = jsonNode.get("city").asText();

            log.info("查询外部天气API - 城市: {}", city);

            // 直接调用外部天气 API（例如：OpenWeatherMap, 和风天气等）
            String response = webClient.get()
                .uri(apiUrl + "?city=" + city + "&key=" + apiKey)
                .retrieve()
                .bodyToMono(String.class)
                .block();

            // 解析 API 响应
            JsonNode weatherData = objectMapper.readTree(response);

            // 根据实际 API 格式提取数据
            String condition = weatherData.path("weather").asText();
            int temperature = weatherData.path("temperature").asInt();
            int humidity = weatherData.path("humidity").asInt();

            return String.format("%s的天气：%s，温度%d°C，湿度%d%%",
                city, condition, temperature, humidity);

        } catch (Exception e) {
            log.error("查询外部天气API失败", e);
            return "查询天气失败：" + e.getMessage();
        }
    }
}
