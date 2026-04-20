package com.agent.domain.service;

import com.agent.domain.model.tool.Tool;
import lombok.extern.slf4j.Slf4j;

/**
 * 工具执行领域服务
 * 负责工具参数验证和执行编排
 */
@Slf4j
public class ToolExecutionDomainService {

    public String execute(Tool tool, String arguments) {
        try {
            return tool.execute(arguments);
        } catch (Exception e) {
            log.error("工具执行失败: {}", e.getMessage(), e);
            return "工具执行失败: " + e.getMessage();
        }
    }

}
