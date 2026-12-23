package com.example.travel.chat;

import com.example.travel.web.ApiExceptionHandler;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * REST endpoints for plain chat, the prompt template and streaming.
 *
 * <pre>
 * POST /api/chat              {"message": "..."}                      -> {"reply": "...", "model": "...", ...}
 * POST /api/chat/destination  {"city": "Lisbon", "style": "food", "days": 3}  -> {"text": "..."}
 * GET  /api/chat/stream?message=...                                   -> text/event-stream
 * </pre>
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatService.ChatAnswer chat(@Valid @RequestBody ChatRequest request) {
        return chatService.ask(request.message());
    }

    @PostMapping("/destination")
    public TextReply destination(@Valid @RequestBody DestinationRequest request) {
        return new TextReply(chatService.describeDestination(request.city(), request.style(), request.days()));
    }

    /**
     * Streams the reply as server-sent events. Each chunk is sent as a small JSON object
     * ({@code {"text":" Paris"}}) rather than raw text, because the SSE format would strip the leading space of a
     * chunk. A final {@code done} event tells the browser to close the connection; errors are sent as an
     * {@code error} event because the HTTP status has already been sent when they happen.
     */
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<TextReply>> stream(@RequestParam @NotBlank @Size(max = 2000) String message) {
        return chatService.stream(message)
                .map(chunk -> ServerSentEvent.builder(new TextReply(chunk)).event("token").build())
                .concatWithValues(ServerSentEvent.builder(new TextReply("")).event("done").build())
                .onErrorResume(e -> Flux.just(ServerSentEvent
                        .builder(new TextReply(ApiExceptionHandler.describe(e)))
                        .event("error").build()));
    }

    public record ChatRequest(@NotBlank @Size(max = 2000) String message) {
    }

    public record DestinationRequest(@NotBlank @Size(max = 80) String city,
                                     @NotBlank @Size(max = 80) String style,
                                     @Min(1) @Max(30) int days) {
    }

    public record TextReply(String text) {
    }
}
