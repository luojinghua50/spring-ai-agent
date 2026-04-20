package com.agent.domain.repository;

import com.agent.domain.model.tool.Tool;

import java.util.List;
import java.util.Optional;

/**
 * 工具仓储接口
 */
public interface ToolRepository {

    void register(Tool tool);

    Optional<Tool> findByName(String name);

    List<Tool> findAll();

    void unregister(String name);
}
