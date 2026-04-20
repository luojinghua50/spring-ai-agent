package com.agent.infrastructure.config;

import com.agent.domain.model.tool.Tool;
import com.agent.domain.repository.ToolRepository;
import com.agent.infrastructure.tool.CalculatorTool;
import com.agent.infrastructure.tool.SimpleWeatherTool;
import com.agent.infrastructure.tool.RealWeatherTool;
import com.agent.infrastructure.tool.ExternalMcpWeatherTool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 工具配置类
 *
 * 架构说明：
 * 1. internalToolRepository: 注册到 McpServer 的内部工具（直接执行逻辑）
 * 2. externalTools: 不注册到 McpServer 的外部工具（调用外部 MCP 服务器）
 * 3. allToolsForAgent: 合并所有工具供 Agent 使用
 */
@Slf4j
@Configuration
public class ToolConfig {

    /**
     * 内部工具仓储 - 注册到 McpServer
     * 这些工具会被 McpServer 暴露，供外部调用
     */
    @Bean
    public ToolRepository internalToolRepository(
            @Value("${third-party.weather.enabled:false}") boolean weatherApiEnabled,
            @Value("${third-party.weather.api-key:}") String weatherApiKey) {
        List<Tool> tools = new ArrayList<>();

        // 内部工具：直接执行逻辑，不会产生循环
        tools.add(new CalculatorTool());
        log.info("注册内部工具: CalculatorTool");

        // 根据配置选择天气工具
        if (weatherApiEnabled && !weatherApiKey.isEmpty()) {
            tools.add(new RealWeatherTool(weatherApiKey));
            log.info("注册内部工具: RealWeatherTool (使用真实API)");
        } else {
            tools.add(new SimpleWeatherTool());
            log.info("注册内部工具: SimpleWeatherTool (使用模拟数据)");
        }

        log.info("内部工具仓储初始化完成，共 {} 个工具", tools.size());
        return new InMemoryToolRepository(tools);
    }

    /**
     * 外部工具列表 - 不注册到 McpServer
     * 这些工具通过 MCP 协议调用外部服务器
     *
     * 只有当配置了外部 MCP 服务器时才启用
     */
    @Bean
    @ConditionalOnProperty(name = "mcp.external.enabled", havingValue = "true")
    public List<Tool> externalTools(
            @Value("${mcp.external.weather.server-url}") String weatherServerUrl) {
        List<Tool> tools = new ArrayList<>();

        // 外部工具：调用外部 MCP 服务器
        tools.add(new ExternalMcpWeatherTool(weatherServerUrl));
        log.info("注册外部工具: ExternalMcpWeatherTool (服务器: {})", weatherServerUrl);

        log.info("外部工具初始化完成，共 {} 个工具", tools.size());
        return tools;
    }

    /**
     * 合并所有工具供 Agent 使用
     * Agent 可以使用内部工具和外部工具
     */
    @Bean
    public List<Tool> allToolsForAgent(
            ToolRepository internalToolRepository,
            @Value("${mcp.external.enabled:false}") boolean externalEnabled,
            Optional<List<Tool>> externalTools) {

        List<Tool> allTools = new ArrayList<>();

        // 添加内部工具
        allTools.addAll(internalToolRepository.findAll());

        // 如果启用了外部工具，添加外部工具
        if (externalEnabled && externalTools.isPresent()) {
            allTools.addAll(externalTools.get());
            log.info("已加载外部工具");
        }

        log.info("所有工具加载完成，共 {} 个工具（内部: {}, 外部: {}）",
            allTools.size(),
            internalToolRepository.findAll().size(),
            externalEnabled && externalTools.isPresent() ? externalTools.get().size() : 0);

        return allTools;
    }

    /**
     * 内存工具仓储实现
     */
    private static class InMemoryToolRepository implements ToolRepository {
        private final List<Tool> tools;

        public InMemoryToolRepository(List<Tool> tools) {
            this.tools = new ArrayList<>(tools);
        }

        @Override
        public void register(Tool tool) {
            if (tool != null && !tools.contains(tool)) {
                tools.add(tool);
            }
        }

        @Override
        public Optional<Tool> findByName(String name) {
            return tools.stream()
                .filter(tool -> tool.getName().equals(name))
                .findFirst();
        }

        @Override
        public List<Tool> findAll() {
            return new ArrayList<>(tools);
        }

        @Override
        public void unregister(String name) {
            tools.removeIf(tool -> tool.getName().equals(name));
        }
    }
}
