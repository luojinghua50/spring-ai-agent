package com.agent.infrastructure.repository;

import com.agent.domain.model.conversation.Conversation;
import com.agent.domain.model.conversation.ConversationId;
import com.agent.domain.repository.ConversationRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存对话仓储实现
 */
public class InMemoryConversationRepository implements ConversationRepository {

    private final Map<String, Conversation> store = new ConcurrentHashMap<>();

    @Override
    public void save(Conversation conversation) {
        store.put(conversation.getId().value(), conversation);
    }

    @Override
    public Optional<Conversation> findById(ConversationId id) {
        return Optional.ofNullable(store.get(id.value()));
    }

    @Override
    public void deleteById(ConversationId id) {
        store.remove(id.value());
    }

    @Override
    public void deleteAll() {
        store.clear();
    }
}
