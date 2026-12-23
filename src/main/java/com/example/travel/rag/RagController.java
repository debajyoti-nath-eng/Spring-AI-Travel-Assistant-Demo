package com.example.travel.rag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * RAG and embedding endpoints.
 *
 * <pre>
 * POST /api/knowledge/ask      {"question": "How much is an extra bag?"}  -> {"answer": "...", "sources": [...]}
 * GET  /api/knowledge/search?q=extra bag&amp;topK=3                         -> [{"source", "score", "text"}]
 * GET  /api/knowledge                                                      -> files and number of chunks loaded
 * POST /api/knowledge/reload                                               -> reloads the documents
 * POST /api/embeddings/similarity {"a": "...", "b": "..."}                 -> {"dimensions": 768, "cosine": 0.71}
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class RagController {

    private final RagService rag;
    private final KnowledgeBase knowledgeBase;

    public RagController(RagService rag, KnowledgeBase knowledgeBase) {
        this.rag = rag;
        this.knowledgeBase = knowledgeBase;
    }

    @PostMapping("/knowledge/ask")
    public RagService.RagAnswer ask(@Valid @RequestBody QuestionRequest request) {
        return rag.ask(request.question());
    }

    @GetMapping("/knowledge/search")
    public List<RagService.Source> search(@RequestParam @NotBlank @Size(max = 500) String q,
                                          @RequestParam(defaultValue = "3") @Min(1) @Max(10) int topK) {
        return rag.search(q, topK);
    }

    @GetMapping("/knowledge")
    public KnowledgeStatus status() {
        return new KnowledgeStatus(knowledgeBase.sources(), knowledgeBase.chunkCount());
    }

    @PostMapping("/knowledge/reload")
    public KnowledgeStatus reload() {
        knowledgeBase.reload();
        return status();
    }

    @PostMapping("/embeddings/similarity")
    public RagService.Similarity similarity(@Valid @RequestBody SimilarityRequest request) {
        return rag.similarity(request.a(), request.b());
    }

    public record QuestionRequest(@NotBlank @Size(max = 1000) String question) {
    }

    public record SimilarityRequest(@NotBlank @Size(max = 1000) String a, @NotBlank @Size(max = 1000) String b) {
    }

    public record KnowledgeStatus(List<String> files, int chunks) {
    }
}
