package com.agent.domain.repository;

import com.agent.domain.model.conversation.Conversation;
import com.agent.domain.model.conversation.ConversationId;

import java.util.Optional;

/**
 * 对话仓储接口
 */
public interface ConversationRepository {

    void save(Conversation conversation);

    Optional<Conversation> findById(ConversationId id);

    void deleteById(ConversationId id);

    void deleteAll();
}
