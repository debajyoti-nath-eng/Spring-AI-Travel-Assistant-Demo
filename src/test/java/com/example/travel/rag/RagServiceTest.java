package com.example.travel.rag;

import com.example.travel.support.FakeChatModel;
import com.example.travel.support.FakeEmbeddingModel;
import com.example.travel.support.TestClients;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** RAG end to end with the real documents, a real SimpleVectorStore and fake (offline) models. */
class RagServiceTest {

    private final FakeEmbeddingModel embeddingModel = new FakeEmbeddingModel();
    private final VectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();
    private final KnowledgeBase knowledgeBase =
            new KnowledgeBase(vectorStore, new PathMatchingResourcePatternResolver(), false);
    private final FakeChatModel chatModel = new FakeChatModel("An extra checked bag costs 45 EUR online.");
    private final RagService rag = new RagService(TestClients.chatClient(chatModel), vectorStore, embeddingModel);

    @BeforeEach
    void load() {
        knowledgeBase.reload();
    }

    @Test
    void knowledgeBaseLoadsEveryDocument() {
        assertThat(knowledgeBase.sources()).containsExactly(
                "baggage-policy.md", "cancellation-and-refunds.md", "loyalty-program.md", "travel-insurance.md");
        assertThat(knowledgeBase.chunkCount()).isGreaterThanOrEqualTo(4);
    }

    @Test
    void reloadReplacesInsteadOfDuplicating() {
        int before = knowledgeBase.chunkCount();
        knowledgeBase.reload();

        assertThat(knowledgeBase.chunkCount()).isEqualTo(before);
        assertThat(rag.search("checked bag", 100)).hasSize(before);
    }

    @Test
    void searchFindsTheMatchingDocument() {
        List<RagService.Source> hits = rag.search("How much is an extra checked bag at the airport?", 1);

        assertThat(hits).singleElement().satisfies(hit -> {
            assertThat(hit.source()).isEqualTo("baggage-policy.md");
            assertThat(hit.score()).isPositive();
        });
    }

    @Test
    void askAddsRetrievedChunksToThePromptAndReturnsSources() {
        RagService.RagAnswer answer = rag.ask("How much does an extra checked bag cost?");

        assertThat(answer.answer()).isEqualTo("An extra checked bag costs 45 EUR online.");
        assertThat(answer.sources()).isNotEmpty().first()
                .extracting(RagService.Source::source).isEqualTo("baggage-policy.md");

        // QuestionAnswerAdvisor put the document text into the user message sent to the model.
        String user = chatModel.lastPrompt().getUserMessage().getText();
        assertThat(user)
                .contains("How much does an extra checked bag cost?")
                .contains("Extra checked bags cost 45 EUR");
    }

    @Test
    void similarityOfIdenticalTextsIsOne() {
        RagService.Similarity same = rag.similarity("extra checked bag", "extra checked bag");
        RagService.Similarity different = rag.similarity("extra checked bag", "loyalty miles expire");

        assertThat(same.cosine()).isCloseTo(1.0, within(0.001));
        assertThat(same.dimensions()).isEqualTo(FakeEmbeddingModel.DIMENSIONS);
        assertThat(different.cosine()).isLessThan(same.cosine());
    }
}
