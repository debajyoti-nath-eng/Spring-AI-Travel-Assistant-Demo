package com.example.travel.memory;

import com.example.travel.support.FakeChatModel;
import com.example.travel.support.TestClients;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;

import static org.assertj.core.api.Assertions.assertThat;

class MemoryChatServiceTest {

    private final FakeChatModel model = new FakeChatModel("Nice to meet you, Priya!", "Your name is Priya.");
    private final ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(20).build();
    private final MemoryChatService service = new MemoryChatService(TestClients.chatClient(model), memory);

    @Test
    void earlierMessagesOfTheSameConversationAreSentAgain() {
        service.send("c1", "Hi, I am Priya.");
        service.send("c1", "What is my name?");

        // The second prompt carries the first exchange before the new question.
        assertThat(model.lastPrompt().getInstructions())
                .extracting(Message::getText)
                .containsSubsequence("Hi, I am Priya.", "Nice to meet you, Priya!", "What is my name?");
        assertThat(service.history("c1"))
                .extracting(Message::getMessageType)
                .containsExactly(MessageType.USER, MessageType.ASSISTANT, MessageType.USER, MessageType.ASSISTANT);
    }

    @Test
    void conversationsAreSeparate() {
        service.send("c1", "Hi, I am Priya.");
        service.send("c2", "What is my name?");

        assertThat(model.lastPrompt().getInstructions())
                .extracting(Message::getText)
                .doesNotContain("Hi, I am Priya.");
        assertThat(service.history("c2")).hasSize(2);
    }

    @Test
    void clearForgetsTheConversation() {
        service.send("c1", "Hi, I am Priya.");
        service.clear("c1");

        assertThat(service.history("c1")).isEmpty();
    }
}
