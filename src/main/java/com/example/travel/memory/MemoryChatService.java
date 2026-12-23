package com.example.travel.memory;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Chat memory with an advisor. Models are stateless: each request must carry the earlier messages of the
 * conversation. {@link MessageChatMemoryAdvisor} does that: before the call it adds the stored messages of the
 * conversation to the prompt, after the call it stores the new user message and the reply.
 *
 * <p>The conversation is chosen per request with the {@link ChatMemory#CONVERSATION_ID} advisor parameter, so
 * one client and one memory serve every user.
 */
@Service
public class MemoryChatService {

    private final ChatClient chatClient;
    private final ChatMemory chatMemory;

    public MemoryChatService(ChatClient chatClient, ChatMemory chatMemory) {
        // mutate() copies the shared client's defaults (system prompt, logger) and adds the memory advisor
        // only for this service.
        this.chatClient = chatClient.mutate()
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
        this.chatMemory = chatMemory;
    }

    public String send(String conversationId, String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    /** The messages stored for a conversation (user and assistant turns), oldest first. */
    public List<Message> history(String conversationId) {
        return chatMemory.get(conversationId);
    }

    public void clear(String conversationId) {
        chatMemory.clear(conversationId);
    }
}
