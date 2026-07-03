package com.example.awsragpipeline.controller;

import java.util.Map;
import com.example.awsragpipeline.service.DocumentIngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Runtime document ingestion endpoint.
 *
 * Upload a document (PDF, DOCX, TXT, HTML, ...) to have it chunked, embedded and
 * stored in the pgVector store so it becomes available for retrieval-augmented chat.
 */
@RestController
@RequestMapping("/api/documents")
@Tag(name = "Documents", description = "Document ingestion and management operations")
public class DocumentController {

    private final DocumentIngestionService ingestionService;

    public DocumentController(DocumentIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping(consumes = "multipart/form-data", produces = "application/json")
    @Operation(
        summary = "Upload and ingest a document",
        description = "Upload a document (PDF, DOCX, TXT, HTML, etc.) to have it chunked, embedded, and stored in the vector database for retrieval-augmented chat. " +
                      "The endpoint accepts multipart/form-data with a 'file' parameter containing the document to upload."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "201",
            description = "Document successfully ingested",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(
                    example = "{\"filename\": \"document.pdf\", \"chunksStored\": 25, \"skipped\": false}",
                    description = "Upload result containing filename, number of chunks stored, and whether the document was skipped due to idempotency"
                )
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "No file provided or file is empty",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(example = "{\"error\": \"No file provided or file is empty.\"}")
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal server error during document processing"
        )
    })
    public ResponseEntity<Map<String, Object>> upload(
            @RequestPart("file")
            MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "No file provided or file is empty."));
        }

        String filename = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename()
                : file.getName();

        int chunksStored = ingestionService.ingest(file.getResource(), filename);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "filename", filename,
                "chunksStored", chunksStored,
                "skipped", chunksStored == 0
        ));
    }

}
