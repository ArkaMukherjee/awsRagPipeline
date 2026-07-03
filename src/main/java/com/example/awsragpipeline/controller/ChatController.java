package com.example.awsragpipeline.controller;

import com.example.awsragpipeline.service.DocumentIngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Retrieval-augmented chat endpoint.
 *
 * The {@link QuestionAnswerAdvisor} retrieves the most relevant chunks from the
 * pgVector store and injects them into the prompt before calling the OpenAI model,
 * so answers are grounded in the ingested documents.
 */
@RestController
@RequestMapping("/api/chat")
@Tag(name = "Chat", description = "Retrieval-augmented chat operations")
public class ChatController {

    private static final Logger logger = LoggerFactory.getLogger(ChatController.class);
    private final OllamaChatModel ollamaChatModel;

    private final VectorStore vectorStore;

    public ChatController(OllamaChatModel ollamaChatModel, VectorStore vectorStore) {
        this.ollamaChatModel = ollamaChatModel;
        this.vectorStore = vectorStore;
    }

    @PostMapping
    @Operation(summary = "Send a chat query",
               description = "Submit a query to the retrieval-augmented chat system. The query will be answered based on ingested documents stored in the vector database.")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Chat response successfully generated",
                    content = @Content(mediaType = "text/plain", schema = @Schema(type = "string"))),
        @ApiResponse(responseCode = "500", description = "Internal server error")
    })
    public String chat(@RequestParam String query) {
        logger.info("Processing chat query: {}", query);
        return ChatClient.builder(ollamaChatModel)
                .build()
                .prompt()
                .advisors(QuestionAnswerAdvisor.builder(vectorStore).build())
                .user(query)
                .call()
                .content();
    }
}
