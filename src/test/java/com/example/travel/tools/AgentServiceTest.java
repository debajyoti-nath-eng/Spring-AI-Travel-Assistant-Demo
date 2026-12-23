package com.example.travel.tools;

import com.example.travel.support.FakeChatModel;
import com.example.travel.support.TestClients;
import org.junit.jupiter.api.Test;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;

import java.time.Clock;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class AgentServiceTest {

    @Test
    void toolsAreOfferedToTheModelWithTheirDescriptions() {
        FakeChatModel model = new FakeChatModel("Your booking WT-1001 is confirmed.");
        ToolCallRecorder recorder = new ToolCallRecorder();
        TravelTools tools = new TravelTools(new BookingRepository(), recorder, Clock.systemUTC());
        AgentService agent = new AgentService(TestClients.chatClient(model), tools, recorder);

        AgentService.AgentAnswer answer = agent.ask("What is the status of WT-1001?");

        assertThat(answer.reply()).isEqualTo("Your booking WT-1001 is confirmed.");
        assertThat(answer.toolCalls()).isEmpty();      // the fake model never asks for a tool

        // Each @Tool method became a tool definition in the request options.
        ToolCallingChatOptions options = (ToolCallingChatOptions) model.lastPrompt().getOptions();
        assertThat(options.getToolCallbacks())
                .extracting(c -> c.getToolDefinition().name())
                .containsExactlyInAnyOrder("getCurrentDate", "findBooking", "getWeatherForecast", "convertCurrency");

        ToolCallback findBooking = options.getToolCallbacks().stream()
                .filter(c -> c.getToolDefinition().name().equals("findBooking")).findFirst().orElseThrow();
        assertThat(findBooking.getToolDefinition().description()).contains("booking by its reference");
        assertThat(findBooking.getToolDefinition().inputSchema()).contains("reference");

        // The system text of the request asks the model to use the tools.
        assertThat(model.lastPrompt().getSystemMessage().getText()).contains("Always use a tool");
    }

    @Test
    void toolCallbackRunsTheJavaMethod() {
        // What Spring AI does when the model asks for a tool: call the callback with JSON arguments.
        ToolCallRecorder recorder = new ToolCallRecorder();
        TravelTools tools = new TravelTools(new BookingRepository(), recorder, Clock.systemUTC());
        ToolCallback findBooking = Arrays.stream(ToolCallbacks.from(tools))
                .filter(c -> c.getToolDefinition().name().equals("findBooking")).findFirst().orElseThrow();

        String result = findBooking.call("{\"reference\":\"WT-1002\"}");

        assertThat(result).contains("Kyoto, Japan").contains("CONFIRMED");
        assertThat(recorder.drain()).containsExactly("findBooking(WT-1002)");
    }
}
