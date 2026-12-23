package com.example.travel;

import com.example.travel.support.FakeChatModel;
import com.example.travel.support.FakeEmbeddingModel;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the real server on a random port (run by Failsafe in {@code mvn verify}) and talks HTTP to it.
 * The models are the offline fakes, so streaming and RAG run end to end without Ollama.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TravelAssistantAppIT {

    @TestConfiguration
    static class FakeModels {
        @Bean
        @Primary
        ChatModel fakeChatModel() {
            return new FakeChatModel("Lisbon is lovely in spring.");
        }

        @Bean
        @Primary
        EmbeddingModel fakeEmbeddingModel() {
            return new FakeEmbeddingModel();
        }
    }

    @LocalServerPort
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void homePageAndHealth() throws Exception {
        assertThat(get("/").body()).contains("Wanderly Travel Assistant");
        assertThat(get("/actuator/health").body()).contains("\"status\":\"UP\"");
    }

    @Test
    void streamSendsTokenEventsThenDone() throws Exception {
        HttpResponse<String> response = get("/api/chat/stream?message="
                + URLEncoder.encode("Tell me about Lisbon", StandardCharsets.UTF_8));

        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("text/event-stream"));
        assertThat(response.body())
                .contains("event:token")
                .contains("{\"text\":\"Lisbon \"}")
                .contains("{\"text\":\"spring.\"}")
                .contains("event:done");
    }

    @Test
    void knowledgeBaseIsLoadedAtStartupAndSearchable() throws Exception {
        assertThat(get("/api/knowledge").body()).contains("baggage-policy.md");
        assertThat(get("/api/knowledge/search?topK=1&q=extra+checked+bag").body()).contains("baggage-policy.md");
        assertThat(post("/api/knowledge/ask", "{\"question\":\"extra checked bag price?\"}").body())
                .contains("\"answer\":\"Lisbon is lovely in spring.\"")
                .contains("baggage-policy.md");
    }
}
