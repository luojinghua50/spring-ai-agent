package com.agent.domain.model.conversation;

/**
 * 消息值对象
 * 表示对话中的一条消息
 */
public record Message(String role, String content, String toolCallId, String name) {

    public Message {
        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("Message role cannot be null or empty");
        }
    }

    public static Message userMessage(String content) {
        return new Message("user", content, null, null);
    }

    public static Message assistantMessage(String content) {
        return new Message("assistant", content, null, null);
    }

    public static Message toolMessage(String toolCallId, String content) {
        return new Message("tool", content, toolCallId, null);
    }

    public static Message systemMessage(String content) {
        return new Message("system", content, null, null);
    }

    public boolean isUserMessage() {
        return "user".equals(role);
    }

    public boolean isAssistantMessage() {
        return "assistant".equals(role);
    }

    public boolean isToolMessage() {
        return "tool".equals(role);
    }
}
