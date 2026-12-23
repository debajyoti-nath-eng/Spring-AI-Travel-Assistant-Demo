package com.example.travel.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The ETL part of RAG: <b>extract</b> the Markdown files in {@code classpath:knowledge/}, <b>transform</b> them
 * into chunks of a few hundred tokens and <b>load</b> the chunks into the {@link VectorStore}. Loading calls the
 * embedding model once per chunk; the vector store keeps the text, the vector and the metadata (here the file
 * name, used to show sources).
 *
 * <p>Runs once when the application is ready, if {@code travel.rag.load-on-startup} is true. If the embedding
 * model is not reachable at that moment the application still starts; call {@code POST /api/knowledge/reload}
 * once it is.
 */
@Component
public class KnowledgeBase {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBase.class);

    private final VectorStore vectorStore;
    private final ResourcePatternResolver resources;
    private final boolean loadOnStartup;
    private final List<String> loadedIds = new ArrayList<>();
    private volatile List<String> sources = List.of();

    public KnowledgeBase(VectorStore vectorStore, ResourcePatternResolver resources,
                         @Value("${travel.rag.load-on-startup:true}") boolean loadOnStartup) {
        this.vectorStore = vectorStore;
        this.resources = resources;
        this.loadOnStartup = loadOnStartup;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void loadOnStartup() {
        if (!loadOnStartup) {
            return;
        }
        try {
            int chunks = reload();
            log.info("Knowledge base loaded: {} chunks from {}", chunks, sources);
        } catch (RuntimeException e) {
            log.warn("Could not load the knowledge base (is the embedding model running?): {}", e.getMessage());
        }
    }

    /** (Re)loads every document and returns the number of chunks stored. */
    public synchronized int reload() {
        List<Document> documents = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (Resource resource : knowledgeFiles()) {
            TextReader reader = new TextReader(resource);
            reader.getCustomMetadata().put("source", resource.getFilename());
            documents.addAll(reader.get());
            names.add(resource.getFilename());
        }

        // Small chunks keep each retrieved piece on one topic; the documents here are short anyway.
        List<Document> chunks = TokenTextSplitter.builder()
                .withChunkSize(120)
                .withMinChunkSizeChars(100)
                .build()
                .apply(documents);

        if (!loadedIds.isEmpty()) {
            vectorStore.delete(loadedIds);
            loadedIds.clear();
        }
        vectorStore.add(chunks);                 // embeds each chunk, then stores it
        chunks.stream().map(Document::getId).forEach(loadedIds::add);
        sources = List.copyOf(names);
        return chunks.size();
    }

    public List<String> sources() {
        return sources;
    }

    public int chunkCount() {
        return loadedIds.size();
    }

    private List<Resource> knowledgeFiles() {
        try {
            return List.of(resources.getResources("classpath:knowledge/*.md")).stream()
                    .filter(Objects::nonNull)
                    .sorted((a, b) -> String.valueOf(a.getFilename()).compareTo(String.valueOf(b.getFilename())))
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("Cannot list classpath:knowledge/*.md", e);
        }
    }
}
