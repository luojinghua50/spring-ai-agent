package com.agent.domain.model.conversation;

import java.util.UUID;

/**
 * 对话ID值对象
 */
public record ConversationId(String value) {

    public ConversationId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("ConversationId cannot be null or empty");
        }
    }

    public static ConversationId generate() {
        return new ConversationId(UUID.randomUUID().toString());
    }

    public static ConversationId of(String value) {
        return new ConversationId(value);
    }
}
