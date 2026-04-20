package com.agent.domain.model.conversation;

import com.agent.domain.model.tool.ToolCall;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 对话聚合根
 * 管理对话生命周期和消息历史
 */
public class Conversation {

    private final ConversationId id;
    private final List<Message> messages;
    private final int maxMessages;

    public Conversation(ConversationId id, int maxMessages) {
        this.id = id;
        this.maxMessages = maxMessages;
        this.messages = new ArrayList<>();
    }

    public Conversation(ConversationId id) {
        this(id, 20);
    }

    public ConversationId getId() {
        return id;
    }

    public List<Message> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    public void addUserMessage(String content) {
        messages.add(Message.userMessage(content));
        trimMessages();
    }

    public void addAssistantMessage(String content) {
        messages.add(Message.assistantMessage(content));
        trimMessages();
    }

    public void addToolMessage(String toolCallId, String result) {
        messages.add(Message.toolMessage(toolCallId, result));
        trimMessages();
    }

    public void addSystemMessage(String content) {
        messages.add(Message.systemMessage(content));
        trimMessages();
    }

    public List<Message> getRecentMessages(int count) {
        if (count >= messages.size()) {
            return Collections.unmodifiableList(messages);
        }
        return Collections.unmodifiableList(
            messages.subList(messages.size() - count, messages.size())
        );
    }

    public void clear() {
        messages.clear();
    }

    private void trimMessages() {
        while (messages.size() > maxMessages) {
            messages.remove(0);
        }
    }

    public int getMessageCount() {
        return messages.size();
    }
}
