# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

A Retrieval-Augmented Generation (RAG) pipeline on **Spring Boot 4.1 / Spring AI 2.0 / Java 21**. Documents are uploaded over REST, chunked, embedded, and stored in **pgVector** (PostgreSQL) on AWS RDS/Aurora. Chat queries are answered grounded in the ingested documents.

Both the chat model and the embedding model are served by a **local Ollama** instance (chat: `llama3.2`, embeddings: `nomic-embed-text`), configured in `application.properties`. OpenAI wiring exists only as commented-out properties — treat Ollama as the active provider when reasoning about the code. The `README.md` is stale on this point (it still describes OpenAI as the active provider, a `mvnw` wrapper, and a `text/plain` chat body); prefer this file and the code over the README.

## Commands

No Maven wrapper is checked in — use a globally installed `mvn` (Windows, PowerShell):

```bash
mvn clean package      # build the jar
mvn test               # run all tests
mvn test -Dtest=DocumentControllerTest                        # run a single test class
mvn test -Dtest=DocumentControllerTest#testUploadDocumentSuccess   # run a single test method
mvn spring-boot:run    # run the app (needs Ollama + env vars below)
```

Required environment variables before running: `DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`. (`OPENAI_API_KEY` is *not* required while Ollama is active.)

Runtime prerequisite: an **Ollama server reachable at `http://localhost:11434`** with both models pulled (`ollama pull llama3.2`, `ollama pull nomic-embed-text`). Override the host with `spring.ai.ollama.base-url`.

For an offline DB, point `DB_HOST=localhost` at a local `pgvector/pgvector:pg16` container and drop `?sslmode=require` from the datasource URL.

## Architecture

Two REST surfaces over Spring AI, both backed by a single Spring-managed `VectorStore` bean (auto-configured by `spring-ai-starter-vector-store-pgvector`):

- **Ingestion** — `DocumentController` (`POST /api/documents`, multipart `file` part) → `DocumentIngestionService.ingest()`: `TikaDocumentReader` reads the file → each chunk tagged with a `source` metadata key (the filename) → `TokenTextSplitter` splits → `vectorStore.accept()` embeds (via Ollama) and stores. Returns `{filename, chunksStored, skipped}`.
- **Query** — `ChatController` (`POST /api/chat`): builds a `ChatClient` over `OllamaChatModel` with a `QuestionAnswerAdvisor` bound to the `VectorStore`; the advisor retrieves relevant chunks and injects them into the prompt automatically. The query arrives as a request parameter (`?query=...`), not a request body.

Key behaviors worth knowing before changing code:

- **Idempotency by filename.** `isDocumentProcessed()` runs a `topK(1)` similarity search filtered on `source == filename`; re-uploading the same filename is a no-op returning `chunksStored: 0` / `skipped: true`. This means updating a document's contents under the same name will *not* re-ingest it.
- **Embedding dimension is coupled to config.** `spring.ai.vectorstore.pgvector.dimensions=768` in `application.properties` must match the embedding model (`nomic-embed-text` = 768). Switching models with a different dimension (e.g. OpenAI `text-embedding-3-small` = 1536) requires dropping and recreating the `vector_store` table: `DROP TABLE IF EXISTS vector_store CASCADE;` then restart. A mismatch surfaces as `ERROR: expected N dimensions, not M`.
- **Schema auto-init.** `spring.ai.vectorstore.pgvector.initialize-schema=true` runs `CREATE EXTENSION IF NOT EXISTS vector` and creates the table on first boot — this needs a DB user with `rds_superuser` (the RDS master user). The pgVector index type is `HNSW`.
- **Startup DDL landmine.** `SqlExecutor` (`config/SqlExecutor.java`) runs `create table test_table (...)` on every `ApplicationReadyEvent` with no `IF NOT EXISTS` — the app starts once against a fresh database and fails on every subsequent boot until the table is dropped. Looks like scratch code; remove or guard it before relying on restarts.
- **Upload cap.** Multipart uploads are limited to 25MB (`spring.servlet.multipart.max-file-size`/`max-request-size`).

## Observability

- **Actuator** is served under **`/manage`** (not `/actuator`) with a broad endpoint exposure list (`health`, `env`, `beans`, `heapdump`, `prometheus`, `auditevents`, `logfile`, ...). `AuditConfig` provides an `InMemoryAuditEventRepository` backing `/manage/auditevents`.
- **OpenTelemetry** via `opentelemetry-spring-boot-starter` (BOM `opentelemetry-instrumentation-bom` in `pom.xml`). `OpenTelemetryConfig` registers an `AutoConfigurationCustomizerProvider` that (a) drops server spans for `^/actuator` paths using `RuleBasedRoutingSampler` and (b) rebuilds the OTLP HTTP span exporter to add an `Authorization: Bearer ...` header — the token is currently a hardcoded `"token"` placeholder in `refreshToken()`.
- `RuleBasedRoutingSampler` comes from **`io.opentelemetry.contrib:opentelemetry-samplers`** (`-alpha` versioned, declared explicitly in `pom.xml`) — the starter alone does not provide it; removing that dependency breaks compilation.
- Note the sampler drops `^/actuator` while the actuator actually lives at `/manage` — actuator spans are therefore *not* currently suppressed; keep the two in sync if you touch either.
- Logs are written to `D:\logs\application.log` (`logging.file.name`); the app package logs at `DEBUG`.

## API docs

Swagger UI at `http://localhost:8080/swagger-ui.html`, OpenAPI JSON at `/v3/api-docs`. Controllers are annotated with springdoc `@Operation`/`@ApiResponse`; `SwaggerConfig` sets the top-level API metadata.