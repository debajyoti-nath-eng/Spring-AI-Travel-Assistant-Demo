package com.example.travel.chat;

import com.example.travel.support.FakeChatModel;
import com.example.travel.support.TestClients;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

class ChatServiceTest {

    private final FakeChatModel model = new FakeChatModel("Pack a warm coat and an umbrella.");
    private final ChatService service = new ChatService(TestClients.chatClient(model),
            new ClassPathResource("prompts/destination.st"));

    @Test
    void askSendsSystemPromptAndUserMessage() {
        ChatService.ChatAnswer answer = service.ask("What should I pack for Amsterdam?");

        assertThat(answer.reply()).isEqualTo("Pack a warm coat and an umbrella.");
        var messages = model.lastPrompt().getInstructions();
        assertThat(messages.getFirst().getMessageType()).isEqualTo(MessageType.SYSTEM);
        assertThat(messages.getFirst().getText()).contains("Wanderly Travel");
        assertThat(messages.getLast().getMessageType()).isEqualTo(MessageType.USER);
        assertThat(messages.getLast().getText()).isEqualTo("What should I pack for Amsterdam?");
    }

    @Test
    void destinationTemplateIsFilledWithParameters() {
        service.describeDestination("Lisbon", "food", 3);

        String user = model.lastPrompt().getUserMessage().getText();
        assertThat(user)
                .contains("Write a short introduction to Lisbon")
                .contains("likes food trips and has 3 days")
                .doesNotContain("{city}", "{style}", "{days}");
    }

    @Test
    void streamDeliversTheReplyInChunks() {
        var chunks = service.stream("Hello").collectList().block();

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(String.join("", chunks)).isEqualTo("Pack a warm coat and an umbrella.");
    }
}
