package com.example.awsragpipeline.controller;

import com.example.awsragpipeline.service.DocumentIngestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit tests for DocumentController.
 * Tests document upload endpoint with multipart file handling.
 */
@DisplayName("DocumentController Tests")
class DocumentControllerTest {

    private MockMvc mockMvc;

    @Mock
    private DocumentIngestionService ingestionService;

    @InjectMocks
    private DocumentController documentController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(documentController).build();
    }

    @Test
    @DisplayName("Should successfully upload and ingest a document")
    void testUploadDocumentSuccess() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test-document.pdf",
                "application/pdf",
                "PDF content".getBytes()
        );

        when(ingestionService.ingest(any(), anyString())).thenReturn(5);

        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename", is("test-document.pdf")))
                .andExpect(jsonPath("$.chunksStored", is(5)))
                .andExpect(jsonPath("$.skipped", is(false)));

        verify(ingestionService).ingest(any(), anyString());
    }

    @Test
    @DisplayName("Should skip duplicate document upload")
    void testUploadDuplicateDocument() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "existing-document.pdf",
                "application/pdf",
                "PDF content".getBytes()
        );

        when(ingestionService.ingest(any(), anyString())).thenReturn(0);

        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename", is("existing-document.pdf")))
                .andExpect(jsonPath("$.chunksStored", is(0)))
                .andExpect(jsonPath("$.skipped", is(true)));
    }

    @Test
    @DisplayName("Should reject empty file")
    void testUploadEmptyFile() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.txt",
                "text/plain",
                new byte[0]
        );

        mockMvc.perform(multipart("/api/documents").file(emptyFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("No file provided or file is empty.")));

        verify(ingestionService, never()).ingest(any(), anyString());
    }

    @Test
    @DisplayName("Should reject request without file parameter")
    void testUploadWithoutFile() throws Exception {
        mockMvc.perform(multipart("/api/documents"))
                .andExpect(status().isBadRequest());

        verify(ingestionService, never()).ingest(any(), anyString());
    }

    @Test
    @DisplayName("Should handle DOCX document upload")
    void testUploadDocxDocument() throws Exception {
        MockMultipartFile docxFile = new MockMultipartFile(
                "file",
                "document.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "DOCX content".getBytes()
        );

        when(ingestionService.ingest(any(), anyString())).thenReturn(10);

        mockMvc.perform(multipart("/api/documents").file(docxFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename", is("document.docx")))
                .andExpect(jsonPath("$.chunksStored", is(10)))
                .andExpect(jsonPath("$.skipped", is(false)));
    }

    @Test
    @DisplayName("Should handle TXT document upload")
    void testUploadTextDocument() throws Exception {
        MockMultipartFile txtFile = new MockMultipartFile(
                "file",
                "notes.txt",
                "text/plain",
                "Plain text content".getBytes()
        );

        when(ingestionService.ingest(any(), anyString())).thenReturn(3);

        mockMvc.perform(multipart("/api/documents").file(txtFile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename", is("notes.txt")))
                .andExpect(jsonPath("$.chunksStored", is(3)));
    }

    @Test
    @DisplayName("Should handle large number of chunks")
    void testUploadDocumentWithManyChunks() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "large-document.pdf",
                "application/pdf",
                "Large PDF content".getBytes()
        );

        when(ingestionService.ingest(any(), anyString())).thenReturn(250);

        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chunksStored", is(250)))
                .andExpect(jsonPath("$.skipped", is(false)));
    }

    @Test
    @DisplayName("Should preserve original filename")
    void testPreserveOriginalFilename() throws Exception {
        String expectedFilename = "My Important Document.pdf";
        MockMultipartFile file = new MockMultipartFile(
                "file",
                expectedFilename,
                "application/pdf",
                "PDF content".getBytes()
        );

        when(ingestionService.ingest(any(), anyString())).thenReturn(5);

        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.filename", is(expectedFilename)));
    }
}

