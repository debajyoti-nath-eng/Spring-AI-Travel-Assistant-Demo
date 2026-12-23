package com.example.travel.support;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import reactor.core.publisher.Flux;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * A {@link ChatModel} for tests: no network, scripted replies, and it keeps every {@link Prompt} it receives so a
 * test can check what the {@code ChatClient} and its advisors actually sent to the model.
 */
public class FakeChatModel implements ChatModel {

    private final Deque<String> replies = new ArrayDeque<>();
    private final List<Prompt> prompts = new ArrayList<>();

    public FakeChatModel(String... replies) {
        this.replies.addAll(List.of(replies));
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        prompts.add(prompt);
        String reply = replies.size() > 1 ? replies.poll() : replies.peek();    // the last reply repeats
        return new ChatResponse(List.of(new Generation(new AssistantMessage(reply == null ? "" : reply))));
    }

    /**
     * Real models return options that implement {@link ToolCallingChatOptions}; the {@code ChatClient} copies them
     * per request and adds the tool definitions to the copy.
     */
    @Override
    public ChatOptions getOptions() {
        return ToolCallingChatOptions.builder().build();
    }

    /** Streams the next reply word by word, the way a real model streams tokens. */
    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        String reply = call(prompt).getResult().getOutput().getText();
        return Flux.fromArray(reply.split("(?<= )"))
                .map(chunk -> new ChatResponse(List.of(new Generation(new AssistantMessage(chunk)))));
    }

    public List<Prompt> prompts() {
        return prompts;
    }

    public Prompt lastPrompt() {
        return prompts.getLast();
    }
}
