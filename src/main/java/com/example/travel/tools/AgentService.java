package com.example.travel.tools;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Tool calling: {@code tools(travelTools)} offers every {@code @Tool} method of {@link TravelTools} to the model
 * for this one request. The model decides which tools to call (possibly several, one after another); Spring AI
 * runs them and feeds the results back until the model gives a normal text answer.
 *
 * <p>To offer the tools on every request instead, use {@code defaultTools(...)} on the {@code ChatClient.Builder}.
 */
@Service
public class AgentService {

    private final ChatClient chatClient;
    private final TravelTools travelTools;
    private final ToolCallRecorder recorder;

    public AgentService(ChatClient chatClient, TravelTools travelTools, ToolCallRecorder recorder) {
        this.chatClient = chatClient;
        this.travelTools = travelTools;
        this.recorder = recorder;
    }

    public AgentAnswer ask(String message) {
        recorder.drain();                                   // start with a clean list on this thread
        String reply = chatClient.prompt()
                // A system text set on the request replaces the client's default system prompt for this call.
                .system("""
                        You are Wanda, the virtual assistant of Wanderly Travel, a fictional travel agency.
                        You can look up bookings, weather forecasts, today's date and currency conversions with the
                        tools you are given. Always use a tool for these facts instead of guessing, and quote the
                        tool results exactly. Keep the answer short.""")
                .user(message)
                .tools(travelTools)
                .call()
                .content();
        return new AgentAnswer(reply, recorder.drain());
    }

    /** The model's answer and the tool calls that were made to produce it. */
    public record AgentAnswer(String reply, List<String> toolCalls) {
    }
}
