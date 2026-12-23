package com.example.travel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Spring AI travel assistant demo.
 *
 * <p>The application is a small assistant for <em>Wanderly Travel</em>, a fictional travel agency. Each package
 * shows one Spring AI feature:
 * <ul>
 *   <li>{@code chat} - {@code ChatClient} fluent API, system prompt, prompt templates and streaming</li>
 *   <li>{@code planner} - structured output: the reply is mapped to Java records</li>
 *   <li>{@code tools} - tool calling with {@code @Tool} methods</li>
 *   <li>{@code memory} - chat memory through {@code MessageChatMemoryAdvisor}</li>
 *   <li>{@code rag} - embeddings, a vector store and retrieval augmented generation</li>
 * </ul>
 * The model provider (Ollama by default, OpenAI or Anthropic by Spring profile) is chosen in configuration only;
 * none of the code depends on a particular provider.
 */
@SpringBootApplication
public class TravelAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(TravelAssistantApplication.class, args);
    }
}
