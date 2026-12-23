package com.example.travel.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.net.ConnectException;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole Spring context with the provider's {@code ChatModel} and {@code EmbeddingModel} replaced by Mockito
 * mocks ({@link MockitoBean}), so no model has to run. Loading the knowledge base at startup is switched off.
 */
@SpringBootTest(properties = "travel.rag.load-on-startup=false")
@AutoConfigureMockMvc
class ApiWebTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ChatModel chatModel;

    @MockitoBean
    EmbeddingModel embeddingModel;

    /** A Mockito mock returns null for getOptions(); real models return their default options. */
    @BeforeEach
    void defaultOptions() {
        given(chatModel.getOptions()).willReturn(ToolCallingChatOptions.builder().build());
    }

    private void modelReplies(String text) {
        given(chatModel.call(any(Prompt.class)))
                .willReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(text)))));
    }

    @Test
    void chatReturnsTheReply() throws Exception {
        modelReplies("Bring an umbrella.");

        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Amsterdam in November?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Bring an umbrella."));
    }

    @Test
    void blankMessageIsRejected() throws Exception {
        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void plannerReturnsStructuredJson() throws Exception {
        modelReplies("""
                {"destination":"Kyoto","days":1,"bestSeason":"Autumn",
                 "itinerary":[{"day":1,"title":"Temples","activities":["Kinkaku-ji"]}],
                 "packingList":["Shoes"],"estimatedBudgetEur":200}""");

        mvc.perform(post("/api/planner/plan").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destination\":\"Kyoto\",\"days\":1,\"interests\":\"temples\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itinerary[0].activities[0]").value("Kinkaku-ji"))
                .andExpect(jsonPath("$.estimatedBudgetEur").value(200));
    }

    @Test
    void plannerValidatesTheNumberOfDays() throws Exception {
        mvc.perform(post("/api/planner/plan").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destination\":\"Kyoto\",\"days\":30,\"interests\":\"temples\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unreadableModelReplyGivesBadGateway() throws Exception {
        modelReplies("I am not JSON");

        mvc.perform(post("/api/planner/plan").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"destination\":\"Kyoto\",\"days\":1,\"interests\":\"temples\"}"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Unexpected model reply"));
    }

    @Test
    void unreachableModelGivesServiceUnavailableWithHint() throws Exception {
        given(chatModel.call(any(Prompt.class)))
                .willThrow(new ResourceAccessException("I/O error", new ConnectException("Connection refused")));

        mvc.perform(post("/api/chat").contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Hi\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value(containsString("Is Ollama running")));
    }

    @Test
    void memoryKeepsTheConversation() throws Exception {
        modelReplies("Hello Priya!");

        mvc.perform(post("/api/conversations/web-1/messages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"I am Priya\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Hello Priya!"));
        mvc.perform(get("/api/conversations/web-1"))
                .andExpect(jsonPath("$[0].role").value("USER"))
                .andExpect(jsonPath("$[1].text").value("Hello Priya!"));
        mvc.perform(delete("/api/conversations/web-1")).andExpect(status().isNoContent());
        mvc.perform(get("/api/conversations/web-1")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidConversationIdIsRejected() throws Exception {
        mvc.perform(get("/api/conversations/not valid!")).andExpect(status().isBadRequest());
    }

    @Test
    void sampleBookingsAreListed() throws Exception {
        mvc.perform(get("/api/agent/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].reference", hasItems("WT-1001", "WT-1004")));
    }

    @Test
    void knowledgeStatusIsEmptyWhenNotLoaded() throws Exception {
        mvc.perform(get("/api/knowledge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chunks").value(0));
    }

    @Test
    void uiIsServed() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Wanderly Travel Assistant")));
    }
}
