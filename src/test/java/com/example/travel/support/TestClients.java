package com.example.travel.support;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.core.io.ClassPathResource;

/** Builds a {@link ChatClient} like the application's one (same system prompt) on top of any {@link ChatModel}. */
public final class TestClients {

    private TestClients() {
    }

    public static ChatClient chatClient(ChatModel model) {
        return ChatClient.builder(model)
                .defaultSystem(new ClassPathResource("prompts/system.st"))
                .build();
    }
}
