package com.example.awsragpipeline.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * Ingests documents into the pgVector store.
 *
 * For a given source document it:
 *   1. Reads the content with Tika (PDF, DOCX, TXT, HTML, ...).
 *   2. Tags each chunk with a "source" metadata key (the filename) for idempotency.
 *   3. Splits the text into token-sized chunks.
 *   4. Embeds (via the OpenAI embedding model) and stores the chunks in the VectorStore.
 *
 * Ingestion is triggered on demand from {@code DocumentController}, not at startup.
 */
@Service
public class DocumentIngestionService {

    private static final Logger logger = LoggerFactory.getLogger(DocumentIngestionService.class);

    private static final String SOURCE_KEY = "source";

    private final VectorStore vectorStore;

    public DocumentIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /**
     * Reads, splits and stores a document under the given source name.
     *
     * @param resource   the document content to ingest
     * @param sourceName the logical name (filename) used for tagging and idempotency
     * @return the number of chunks stored, or 0 if the source was already ingested
     */
    public int ingest(Resource resource, String sourceName) {
        if (isDocumentProcessed(sourceName)) {
            logger.info("'{}' was already processed, skipping.", sourceName);
            return 0;
        }

        logger.info("Ingesting '{}'", sourceName);

        // Step 1: read the raw content.
        TikaDocumentReader reader = new TikaDocumentReader(resource);
        List<Document> documents = reader.read();

        // Step 2: tag each document with the source filename so idempotency checks and
        // metadata filtering work regardless of how the resource was named.
        documents.forEach(document -> document.getMetadata().put(SOURCE_KEY, sourceName));

        // Step 3: split into token-sized chunks (metadata is carried over to each chunk).
        TextSplitter splitter = new TokenTextSplitter();
        List<Document> chunks = splitter.split(documents);

        // Step 4: embed + store.
        vectorStore.accept(chunks);

        logger.info("Stored {} chunk(s) for '{}'", chunks.size(), sourceName);
        return chunks.size();
    }

    /**
     * @return true if at least one chunk with the given source is already stored.
     */
    public boolean isDocumentProcessed(String sourceName) {
        Filter.Expression filter = new Filter.Expression(
                Filter.ExpressionType.EQ,
                new Filter.Key(SOURCE_KEY),
                new Filter.Value(sourceName)
        );
        List<Document> results = vectorStore.similaritySearch(SearchRequest.builder()
                .query("")
                .filterExpression(filter)
                .topK(1)
                .build());

        return !results.isEmpty();
    }

}
