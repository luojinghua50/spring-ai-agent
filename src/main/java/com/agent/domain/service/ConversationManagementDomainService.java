package com.agent.domain.service;

import com.agent.domain.model.conversation.Conversation;
import com.agent.domain.model.conversation.ConversationId;
import com.agent.domain.repository.ConversationRepository;

/**
 * 对话管理领域服务
 * 负责对话上下文管理和消息历史维护
 */
public class ConversationManagementDomainService {

    private final ConversationRepository conversationRepository;

    public ConversationManagementDomainService(ConversationRepository conversationRepository) {
        this.conversationRepository = conversationRepository;
    }

    public Conversation getOrCreateConversation(String conversationIdStr) {
        ConversationId id = conversationIdStr != null && !conversationIdStr.isBlank()
            ? ConversationId.of(conversationIdStr)
            : ConversationId.generate();

        return conversationRepository.findById(id)
            .orElseGet(() -> {
                Conversation conversation = new Conversation(id);
                conversationRepository.save(conversation);
                return conversation;
            });
    }

    public void saveConversation(Conversation conversation) {
        conversationRepository.save(conversation);
    }

    public void deleteConversation(String conversationIdStr) {
        if (conversationIdStr != null && !conversationIdStr.isBlank()) {
            conversationRepository.deleteById(ConversationId.of(conversationIdStr));
        }
    }

    public void clearAllConversations() {
        conversationRepository.deleteAll();
    }
}
