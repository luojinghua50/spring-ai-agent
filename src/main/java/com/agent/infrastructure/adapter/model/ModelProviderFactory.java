package com.agent.infrastructure.adapter.model;

import com.agent.domain.model.conversation.Message;
import com.agent.domain.model.tool.ToolDefinition;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 模型提供者工厂
 * 用于根据模型名称获取对应的模型提供者
 */
@Slf4j
@Component
public class ModelProviderFactory {

    private final Map<String, ModelProviderAdapter> providers = new HashMap<>();

    public ModelProviderFactory(
            @Autowired(required = false) @Qualifier("claudeProvider") ModelProviderAdapter claudeProvider,
            @Autowired(required = false) @Qualifier("qwenProvider") ModelProviderAdapter qwenProvider,
            @Autowired(required = false) @Qualifier("doubaoProvider") ModelProviderAdapter doubaoProvider) {

        if (claudeProvider != null) {
            providers.put("claude", claudeProvider);
            log.info("注册Claude模型提供者");
        }

        if (qwenProvider != null) {
            providers.put("qwen", qwenProvider);
            log.info("注册千问模型提供者");
        }

        if (doubaoProvider != null) {
            providers.put("doubao", doubaoProvider);
            log.info("注册豆包模型提供者");
        }

        if (providers.isEmpty()) {
            log.warn("没有可用的模型提供者");
        }
    }

    /**
     * 根据模型名称获取提供者
     */
    public ModelProviderAdapter getProvider(String modelName) {
        ModelProviderAdapter provider = providers.get(modelName);
        if (provider == null) {
            throw new IllegalArgumentException("不支持的模型: " + modelName + "，可用模型: " + providers.keySet());
        }
        return provider;
    }

    /**
     * 获取所有可用的模型名称
     */
    public List<String> getAvailableModels() {
        return List.copyOf(providers.keySet());
    }

    /**
     * 测试模型调用
     */
    public ModelProviderAdapter.ModelResponse testModel(String modelName, String testMessage) {
        ModelProviderAdapter provider = getProvider(modelName);
        List<Message> messages = List.of(Message.userMessage(testMessage));
        return provider.chat(messages, List.of());
    }
}
