package com.example.travel.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.time.Clock;

/**
 * Spring AI beans shared by the features.
 *
 * <p>The starters already auto-configure a {@code ChatModel}, an {@code EmbeddingModel} and a prototype
 * {@link ChatClient.Builder} for the active provider. This class only adds what is specific to the application.
 */
@Configuration
public class AiConfig {

    /**
     * The main {@link ChatClient}. Everything set here with {@code default...} applies to every request made with
     * this client; a single request can still add or override it (see the services).
     *
     * @param builder      auto-configured builder, already bound to the active {@code ChatModel}
     * @param systemPrompt the system prompt, kept in a resource file so it can be edited without touching code
     */
    @Bean
    ChatClient chatClient(ChatClient.Builder builder,
                          @Value("classpath:prompts/system.st") Resource systemPrompt) {
        return builder
                .defaultSystem(systemPrompt)
                // Logs each request and response at DEBUG level (logging.level.org.springframework.ai.chat.client.advisor)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    /**
     * Chat memory: keeps the last 20 messages of each conversation, in memory. Spring AI would auto-configure the
     * same bean; it is declared here to make the choice visible. For persistent memory replace the repository
     * with a JDBC, Cassandra, Neo4j or other {@code ChatMemoryRepository}.
     */
    @Bean
    ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .maxMessages(20)
                .build();
    }

    /**
     * An in-memory vector store. {@code SimpleVectorStore} computes cosine similarity in plain Java, which is fine
     * for a few hundred chunks. For real data switch to PGvector, Redis, Elasticsearch, Chroma and so on by
     * adding their starter: the code only uses the {@link VectorStore} interface.
     */
    @Bean
    VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }

    /** Clock used by the tools ("today"), replaceable in tests. */
    @Bean
    Clock clock() {
        return Clock.systemDefaultZone();
    }
}
