package com.agent.infrastructure.config;

import com.agent.domain.repository.ConversationRepository;
import com.agent.domain.repository.ModelConfigRepository;
import com.agent.domain.service.AgentExecutionDomainService;
import com.agent.domain.service.ConversationManagementDomainService;
import com.agent.domain.service.ToolExecutionDomainService;
import com.agent.infrastructure.adapter.model.ModelProviderAdapter;
import com.agent.infrastructure.adapter.model.OpenAIProviderAdapter;
import com.agent.infrastructure.repository.InMemoryConversationRepository;
import com.agent.infrastructure.repository.InMemoryModelConfigRepository;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * DDD架构Bean配置
 */
@Configuration
public class BeanConfig {

    // 仓储层Bean
    @Bean
    public ConversationRepository conversationRepository() {
        return new InMemoryConversationRepository();
    }

    @Bean
    public ModelConfigRepository modelConfigRepository() {
        return new InMemoryModelConfigRepository();
    }

    // 领域服务Bean
    @Bean
    public ToolExecutionDomainService toolExecutionDomainService() {
        return new ToolExecutionDomainService();
    }

    @Bean
    public ConversationManagementDomainService conversationManagementDomainService(
        ConversationRepository conversationRepository
    ) {
        return new ConversationManagementDomainService(conversationRepository);
    }

    @Bean
    public AgentExecutionDomainService agentExecutionDomainService(
        ToolExecutionDomainService toolExecutionDomainService
    ) {
        return new AgentExecutionDomainService(toolExecutionDomainService);
    }

    // 模型适配器Bean
    @Bean("openai")
    public ModelProviderAdapter openAIProviderAdapter(OpenAiChatModel chatModel) {
        return new OpenAIProviderAdapter(chatModel);
    }
}
