package com.agent.infrastructure.tool;

import com.agent.domain.model.tool.Tool;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.HashMap;
import java.util.Map;

/**
 * 真实天气工具 - 直接调用三方天气API
 * 注册到 McpServer，不会产生循环
 */
@Slf4j
public class RealWeatherTool extends Tool {

    private final WebClient webClient;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    public RealWeatherTool(String apiKey) {
        super(
            "get_weather",
            "查询指定城市的实时天气信息（温度、湿度、天气状况等）",
            createParameters()
        );
        this.apiKey = apiKey;
        this.webClient = WebClient.builder()
            .baseUrl("https://api.openweathermap.org/data/2.5")
            .build();
        this.objectMapper = new ObjectMapper();
    }

    private static Map<String, Object> createParameters() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");

        Map<String, Object> properties = new HashMap<>();
        Map<String, Object> cityParam = new HashMap<>();
        cityParam.put("type", "string");
        cityParam.put("description", "城市名称，例如：北京、上海、厦门");
        properties.put("city", cityParam);

        schema.put("properties", properties);
        schema.put("required", new String[]{"city"});

        return schema;
    }

    @Override
    protected String doExecute(String arguments) {
        try {
            log.info("执行真实天气查询 - 参数: {}", arguments);

            // 解析参数
            JsonNode argsNode = objectMapper.readTree(arguments);
            String city = argsNode.get("city").asText();

            log.info("查询城市: {}", city);

            // 调用 OpenWeatherMap API
            String response = webClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/weather")
                    .queryParam("q", city)
                    .queryParam("appid", apiKey)
                    .queryParam("units", "metric")  // 摄氏度
                    .queryParam("lang", "zh_cn")    // 中文
                    .build())
                .retrieve()
                .bodyToMono(String.class)
                .block();

            log.info("API响应: ", response);

            // 解析响应
            JsonNode weatherData = objectMapper.readTree(response);

            // 提取关键信息
            String cityName = weatherData.get("name").asText();
            double temp = weatherData.get("main").get("temp").asDouble();
            int humidity = weatherData.get("main").get("humidity").asInt();
            String description = weatherData.path("weather").get(0).get("description").asText();

            String result = String.format(
                "城市：%s\n温度：%.1f°C\n湿度：%d%%\n天气：%s",
                cityName, temp, humidity, description
            );

            log.info("天气查询结果: ", result);
            return result;

        } catch (Exception e) {
            log.error("天气查询失败", e);
            return "天气查询失败: " + e.getMessage();
        }
    }
}
