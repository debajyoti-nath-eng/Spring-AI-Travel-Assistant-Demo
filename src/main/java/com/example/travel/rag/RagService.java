package com.example.travel.rag;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Retrieval augmented generation (RAG) and the embeddings behind it.
 *
 * <ul>
 *   <li>{@link #ask} - {@link QuestionAnswerAdvisor} searches the vector store for chunks similar to the
 *       question and adds them to the prompt, with an instruction to answer from that context only.</li>
 *   <li>{@link #search} - the similarity search alone, without the chat model, to see what RAG retrieves.</li>
 *   <li>{@link #similarity} - two texts turned into vectors by the {@link EmbeddingModel} and compared.</li>
 * </ul>
 */
@Service
public class RagService {

    /** Number of chunks added to the prompt. */
    static final int TOP_K = 3;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final EmbeddingModel embeddingModel;

    public RagService(ChatClient chatClient, VectorStore vectorStore, EmbeddingModel embeddingModel) {
        this.chatClient = chatClient;
        this.vectorStore = vectorStore;
        this.embeddingModel = embeddingModel;
    }

    public RagAnswer ask(String question) {
        QuestionAnswerAdvisor rag = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(TOP_K).build())
                .build();

        // chatClientResponse() gives the reply plus the advisor context, where the advisor left the documents it used.
        ChatClientResponse response = chatClient.prompt()
                .user(question)
                .advisors(rag)
                .call()
                .chatClientResponse();

        String answer = response.chatResponse().getResult().getOutput().getText();
        return new RagAnswer(answer, toSources(retrievedDocuments(response)));
    }

    public List<Source> search(String query, int topK) {
        return toSources(vectorStore.similaritySearch(SearchRequest.builder().query(query).topK(topK).build()));
    }

    public Similarity similarity(String a, String b) {
        float[] va = embeddingModel.embed(a);
        float[] vb = embeddingModel.embed(b);
        return new Similarity(va.length, Math.round(cosine(va, vb) * 1000.0) / 1000.0);
    }

    /** Cosine similarity: 1 means same direction (same meaning), around 0 means unrelated. */
    static double cosine(float[] a, float[] b) {
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    @SuppressWarnings("unchecked")
    private static List<Document> retrievedDocuments(ChatClientResponse response) {
        Object fromContext = response.context().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        if (fromContext instanceof List<?> list) {
            return (List<Document>) list;
        }
        Object fromMetadata = response.chatResponse().getMetadata().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        return fromMetadata instanceof List<?> list ? (List<Document>) list : List.of();
    }

    private static List<Source> toSources(List<Document> documents) {
        return documents.stream()
                .map(d -> new Source(String.valueOf(d.getMetadata().get("source")),
                        d.getScore() == null ? null : Math.round(d.getScore() * 1000.0) / 1000.0,
                        d.getText()))
                .toList();
    }

    public record RagAnswer(String answer, List<Source> sources) {
    }

    /** A retrieved chunk: file it came from, similarity score (higher is closer) and its text. */
    public record Source(String source, Double score, String text) {
    }

    public record Similarity(int dimensions, double cosine) {
    }
}
