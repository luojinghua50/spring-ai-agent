package com.agent.infrastructure.config;

import com.agent.domain.model.tool.Tool;
import com.agent.domain.repository.ToolRepository;
import com.agent.infrastructure.mcp.McpClient;
import com.agent.infrastructure.tool.CalculatorTool;
import com.agent.infrastructure.tool.SimpleWeatherTool;
import com.agent.infrastructure.tool.McpWeatherTool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 工具配置类 - 分层架构示例
 * 注意：此配置类已禁用，使用 ToolConfig 作为主配置
 */
@Slf4j
//@Configuration
public class ToolConfigLayered {

    /**
     * 内部工具仓储 - 注册到 McpServer
     * 这些工具直接执行逻辑，不会产生循环调用
     */
    @Bean
    public ToolRepository internalToolRepository() {
        List<Tool> tools = new ArrayList<>();

        // 内部工具：直接执行
        tools.add(new CalculatorTool());
        tools.add(new SimpleWeatherTool());

        log.info("内部工具仓储初始化完成，共 {} 个工具", tools.size());
        return new InMemoryToolRepository(tools);
    }

    /**
     * 代理工具列表 - 不注册到 McpServer
     * 这些工具通过 MCP 调用外部服务器
     */
    @Bean
    public List<Tool> proxyTools(
            McpClient mcpClient,
            @Value("${mcp.weather.server-url:http://localhost:3000}") String weatherServerUrl) {
        List<Tool> tools = new ArrayList<>();

        // 代理工具：调用外部 MCP 服务器
        // 注意：这里配置 mcpClient 使用外部服务器
        tools.add(new McpWeatherTool(mcpClient, weatherServerUrl));

        log.info("代理工具初始化完成，共 {} 个工具", tools.size());
        return tools;
    }

    /**
     * 合并所有工具供 Agent 使用
     */
    @Bean
    public List<Tool> allTools(
            ToolRepository internalToolRepository,
            List<Tool> proxyTools) {
        List<Tool> allTools = new ArrayList<>();
        allTools.addAll(internalToolRepository.findAll());
        allTools.addAll(proxyTools);

        log.info("所有工具加载完成，共 {} 个工具", allTools.size());
        return allTools;
    }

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
