package com.example.travel.planner;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Structured output: instead of {@code content()} the services call {@code entity(...)}, which returns Java
 * objects. Behind the scenes a {@code BeanOutputConverter} appends "reply with JSON matching this schema" to the
 * prompt and parses the reply with Jackson.
 */
@Service
public class TripPlannerService {

    private final ChatClient chatClient;

    public TripPlannerService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    /** Maps the reply to a single record: {@code entity(Class)}. */
    public TripPlan plan(String destination, int days, String interests) {
        return chatClient.prompt()
                .user(u -> u.text("""
                                Plan a {days}-day trip to {destination} for a traveller interested in {interests}.
                                Keep activity descriptions short.""")
                        .param("days", days)
                        .param("destination", destination)
                        .param("interests", interests))
                // A low temperature makes small local models follow the JSON format more reliably.
                .options(ChatOptions.builder().temperature(0.2))
                .call()
                .entity(TripPlan.class);
    }

    /**
     * Maps the reply to a generic type: {@code entity(ParameterizedTypeReference)} is needed for a
     * {@code List<DestinationIdea>} because a {@code Class} literal cannot carry the element type.
     */
    public List<DestinationIdea> suggest(String preference, int count) {
        return chatClient.prompt()
                .user(u -> u.text("Suggest {count} travel destinations for this wish: {preference}")
                        .param("count", count)
                        .param("preference", preference))
                .options(ChatOptions.builder().temperature(0.2))
                .call()
                .entity(new ParameterizedTypeReference<List<DestinationIdea>>() {
                });
    }
}
