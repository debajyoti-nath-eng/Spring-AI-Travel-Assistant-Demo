package com.example.travel.chat;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Map;

/**
 * The basics of the {@link ChatClient} fluent API: a single call, a call with a prompt template and a streamed
 * call. The system prompt ({@code prompts/system.st}) is set once as a default in
 * {@link com.example.travel.config.AiConfig}, so it is not repeated here.
 */
@Service
public class ChatService {

    private final ChatClient chatClient;
    private final Resource destinationTemplate;

    public ChatService(ChatClient chatClient,
                       @Value("classpath:prompts/destination.st") Resource destinationTemplate) {
        this.chatClient = chatClient;
        this.destinationTemplate = destinationTemplate;
    }

    /**
     * Simplest possible call: one user message in, the text of the reply out. {@code chatResponse()} instead of
     * {@code content()} also gives the metadata, used here to show the model name and token usage.
     */
    public ChatAnswer ask(String message) {
        ChatResponse response = chatClient.prompt()
                .user(message)
                .call()
                .chatResponse();

        String text = response.getResult().getOutput().getText();
        Usage usage = response.getMetadata().getUsage();
        return new ChatAnswer(text, response.getMetadata().getModel(),
                usage.getPromptTokens(), usage.getCompletionTokens());
    }

    /**
     * Prompt template: {@code prompts/destination.st} contains placeholders such as {@code {city}} that are filled
     * from the parameter map. The default renderer uses StringTemplate syntax with curly braces.
     */
    public String describeDestination(String city, String style, int days) {
        return chatClient.prompt()
                .user(u -> u.text(destinationTemplate)
                        .params(Map.of("city", city, "style", style, "days", days)))
                .call()
                .content();
    }

    /**
     * Streaming: {@code stream()} instead of {@code call()} returns the reply as a {@link Flux} of small text
     * chunks as soon as the model produces them. The controller forwards them as server-sent events.
     */
    public Flux<String> stream(String message) {
        return chatClient.prompt()
                .user(message)
                .stream()
                .content();
    }

    /** Reply of {@link #ask(String)} with a little metadata. Token counts are null if the provider does not report them. */
    public record ChatAnswer(String reply, String model, Integer promptTokens, Integer completionTokens) {
    }
}
