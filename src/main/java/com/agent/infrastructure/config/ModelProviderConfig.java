package com.agent.infrastructure.config;

import com.agent.infrastructure.adapter.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 模型提供者配置类
 */
@Slf4j
@Configuration
public class ModelProviderConfig {

    @Value("${model.claude.api-key:VZA2UFS3-22UA-HZN4-E8F3-PBSR62V17B46}")
    private String claudeApiKey;

    @Value("${model.claude.base-url:https://yunyi.rdzhvip.com/claude}")
    private String claudeBaseUrl;

    @Value("${model.claude.model:claude-3-5-sonnet-20241022}")
    private String claudeModel;

    @Value("${model.qwen.api-key:}")
    private String qwenApiKey;

    @Value("${model.qwen.model:qwen-max}")
    private String qwenModel;

    @Value("${model.doubao.api-key:}")
    private String doubaoApiKey;

    @Value("${model.doubao.model:doubao-pro-32k}")
    private String doubaoModel;

    @Bean(name = "claudeProvider")
    public ModelProviderAdapter claudeProvider() {
        log.info("初始化Claude模型提供者: model={}, baseUrl={}", claudeModel, claudeBaseUrl);
        return new ClaudeProviderAdapter(claudeApiKey, claudeBaseUrl, claudeModel);
    }

    @Bean(name = "qwenProvider")
    @ConditionalOnProperty(name = "model.qwen.api-key")
    public ModelProviderAdapter qwenProvider() {
        log.info("初始化千问模型提供者: model={}", qwenModel);
        return new QwenProviderAdapter(qwenApiKey, qwenModel);
    }

    @Bean(name = "doubaoProvider")
    @ConditionalOnProperty(name = "model.doubao.api-key")
    public ModelProviderAdapter doubaoProvider() {
        log.info("初始化豆包模型提供者: model={}", doubaoModel);
        return new DoubaoProviderAdapter(doubaoApiKey, doubaoModel);
    }
}
