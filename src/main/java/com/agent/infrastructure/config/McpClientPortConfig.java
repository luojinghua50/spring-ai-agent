package com.agent.infrastructure.config;

import com.agent.infrastructure.mcp.McpClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

/**
 * MCP 客户端端口配置
 * 在 Web 服务器启动后更新 MCP 客户端的实际端口
 */
@Slf4j
@Component
public class McpClientPortConfig implements ApplicationListener<WebServerInitializedEvent> {

    @Autowired(required = false)
    private McpClient mcpClient;

    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        if (mcpClient != null) {
            int port = event.getWebServer().getPort();
            log.info("Web 服务器启动完成，端口: {}", port);
            mcpClient.setActualPort(port);
        }
    }
}
