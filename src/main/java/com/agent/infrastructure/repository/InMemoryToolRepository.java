package com.agent.infrastructure.repository;

import com.agent.domain.model.tool.Tool;
import com.agent.domain.repository.ToolRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存工具仓储实现
 */
public class InMemoryToolRepository implements ToolRepository {

    private final Map<String, Tool> store = new ConcurrentHashMap<>();

    @Override
    public void register(Tool tool) {
        store.put(tool.getName(), tool);
    }

    @Override
    public Optional<Tool> findByName(String name) {
        return Optional.ofNullable(store.get(name));
    }

    @Override
    public List<Tool> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void unregister(String name) {
        store.remove(name);
    }
}
