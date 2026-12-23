package com.example.travel.memory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Chat memory endpoints. The conversation id is part of the path; use any id you like.
 *
 * <pre>
 * POST   /api/conversations/{id}/messages  {"message": "My name is Priya"}  -> {"reply": "..."}
 * GET    /api/conversations/{id}                                         -> [{"role": "USER", "text": "..."}, ...]
 * DELETE /api/conversations/{id}                                         -> 204
 * </pre>
 */
@RestController
@RequestMapping("/api/conversations/{id}")
public class MemoryController {

    /** Conversation ids: 1 to 64 letters, digits, dots, dashes or underscores. */
    static final String ID_PATTERN = "[A-Za-z0-9._-]{1,64}";

    private final MemoryChatService memoryChat;

    public MemoryController(MemoryChatService memoryChat) {
        this.memoryChat = memoryChat;
    }

    @PostMapping("/messages")
    public Reply send(@PathVariable @Pattern(regexp = ID_PATTERN) String id, @Valid @RequestBody MessageRequest request) {
        return new Reply(memoryChat.send(id, request.message()));
    }

    @GetMapping
    public List<StoredMessage> history(@PathVariable @Pattern(regexp = ID_PATTERN) String id) {
        return memoryChat.history(id).stream()
                .map(m -> new StoredMessage(m.getMessageType().name(), m.getText()))
                .toList();
    }

    @DeleteMapping
    public ResponseEntity<Void> clear(@PathVariable @Pattern(regexp = ID_PATTERN) String id) {
        memoryChat.clear(id);
        return ResponseEntity.noContent().build();
    }

    public record MessageRequest(@NotBlank @Size(max = 2000) String message) {
    }

    public record Reply(String reply) {
    }

    public record StoredMessage(String role, String text) {
    }
}
