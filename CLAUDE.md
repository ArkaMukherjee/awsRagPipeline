# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

A Retrieval-Augmented Generation (RAG) pipeline on **Spring Boot 4.1 / Spring AI 2.0 / Java 21**. Documents are uploaded over REST, chunked, embedded, and stored in **pgVector** (PostgreSQL) on AWS RDS/Aurora. Chat queries are answered grounded in the ingested documents.

Both the chat model and the embedding model are served by a **local Ollama** instance (chat: `llama3.2`, embeddings: `nomic-embed-text`), configured in `application.properties`. OpenAI wiring exists but is commented out — the `spring-ai-starter-model-openai` dependency in `pom.xml` and the `spring.ai.openai.*` properties are disabled in favor of `spring-ai-starter-model-ollama`. Treat Ollama as the active provider when reasoning about the code.

Note: this module lives inside a larger git repo (`Backend Workspace/`) alongside sibling projects `LocalRagSystem/` and `mcp-git-integration/`. The git root is the parent directory, not this folder.

## Commands

Run from this `AwsRagPipeline/` directory (Windows, PowerShell):

```bash
.\mvnw.cmd clean package      # build the jar
.\mvnw.cmd test               # run all tests
.\mvnw.cmd test -Dtest=ChatControllerTest#testChatWithValidQuery   # run a single test
.\mvnw.cmd spring-boot:run    # run the app (needs Ollama + env vars below)
```

Required environment variables before running: `DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`. (`OPENAI_API_KEY` is *not* required while Ollama is active — the OpenAI properties are commented out.)

Runtime prerequisite: an **Ollama server reachable at `http://localhost:11434`** with both models pulled (`ollama pull llama3.2`, `ollama pull nomic-embed-text`). Override the host with `spring.ai.ollama.base-url`.

For an offline DB, point `DB_HOST=localhost` at a local `pgvector/pgvector:pg16` container and drop `?sslmode=require` from the datasource URL.

## Architecture

Two REST surfaces over Spring AI, both backed by a single Spring-managed `VectorStore` bean (auto-configured by `spring-ai-starter-vector-store-pgvector`):

- **Ingestion** — `DocumentController` (`POST /api/documents`, multipart `file` part) → `DocumentIngestionService.ingest()`: `TikaDocumentReader` reads the file → each chunk tagged with a `source` metadata key (the filename) → `TokenTextSplitter` splits → `vectorStore.accept()` embeds (via Ollama) and stores. Returns `{filename, chunksStored, skipped}`.
- **Query** — `ChatController` (`POST /api/chat`, `query` request parameter): builds a `ChatClient` over `OllamaChatModel` with a `QuestionAnswerAdvisor` bound to the `VectorStore`; the advisor retrieves relevant chunks and injects them into the prompt automatically. Note the query arrives as a request parameter (`?query=...`), not a `text/plain` body — the `ChatControllerTest` fixtures that post a `text/plain` body are stale and do not reflect the controller signature.

Key behaviors worth knowing before changing code:

- **Idempotency by filename.** `isDocumentProcessed()` runs a `topK(1)` similarity search filtered on `source == filename`; re-uploading the same filename is a no-op returning `chunksStored: 0` / `skipped: true`. This means updating a document's contents under the same name will *not* re-ingest it.
- **Embedding dimension is coupled to config.** `spring.ai.vectorstore.pgvector.dimensions=768` in `application.properties` must match the embedding model (`nomic-embed-text` = 768). Switching models with a different dimension (e.g. OpenAI `text-embedding-3-small` = 1536) requires dropping and recreating the `vector_store` table: `DROP TABLE IF EXISTS vector_store CASCADE;` then restart. A mismatch surfaces as `ERROR: expected N dimensions, not M`.
- **Schema auto-init.** `spring.ai.vectorstore.pgvector.initialize-schema=true` runs `CREATE EXTENSION IF NOT EXISTS vector` and creates the table on first boot — this needs a DB user with `rds_superuser` (the RDS master user). The pgVector index type is `HNSW`.
- **Upload cap.** Multipart uploads are limited to 25MB (`spring.servlet.multipart.max-file-size`/`max-request-size`).

## API docs

Swagger UI at `http://localhost:8080/swagger-ui.html`, OpenAPI JSON at `/v3/api-docs`. Controllers are annotated with springdoc `@Operation`/`@ApiResponse`; `SwaggerConfig` sets the top-level API metadata.