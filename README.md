# AwsRagPipeline

A Retrieval-Augmented Generation (RAG) pipeline built on **Spring AI 2.0**, **Java 21**, and **OpenAI**, backed by **pgVector on AWS** (RDS / Aurora PostgreSQL).

Upload documents over REST → they are chunked, embedded with OpenAI, and stored in pgVector. Ask questions over `/api/chat` and answers are grounded in the ingested documents via Spring AI's `QuestionAnswerAdvisor`.

## Stack

| | |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.0 |
| Spring AI | 2.0.0 (GA) |
| Chat model | OpenAI `gpt-4o-mini` |
| Embedding model | OpenAI `text-embedding-3-small` (1536 dims) |
| Vector store | PostgreSQL + pgvector (AWS RDS / Aurora) |

## Architecture

**Ingestion (`POST /api/documents`)** — `DocumentController` accepts a multipart file → `DocumentIngestionService` reads it with `TikaDocumentReader`, tags each chunk with a `source` (filename) metadata key, splits with `TokenTextSplitter`, embeds via OpenAI, and stores in the `VectorStore`. Re-uploading the same filename is a no-op (idempotency via `isDocumentProcessed`).

**Query (`POST /api/chat`)** — `ChatController` builds a `ChatClient` over `OpenAiChatModel` with a `QuestionAnswerAdvisor` bound to the vector store; the advisor retrieves relevant chunks and injects them into the prompt automatically.

## AWS pgVector setup

1. **Create the database.** Provision an **RDS PostgreSQL 15+** or **Aurora PostgreSQL** instance. Note the endpoint, database name, master username, and password. pgvector is supported as a built-in extension on these engines.
2. **Enable pgvector.** The app runs `CREATE EXTENSION IF NOT EXISTS vector` on first boot (`spring.ai.vectorstore.pgvector.initialize-schema=true`), which requires the **master user** (has `rds_superuser`). If you connect with a restricted app user instead, pre-create it once:
   ```sql
   CREATE EXTENSION IF NOT EXISTS vector;
   ```
3. **Network.** Add an inbound rule to the DB security group allowing **TCP 5432** from the application host / VPC.
4. **TLS.** The JDBC URL uses `?sslmode=require`. For stricter verification (`verify-full`), download the [RDS CA bundle](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/UsingWithRDS.SSL.html) and reference it in the URL.
5. **Secrets.** In production, source `OPENAI_API_KEY` and DB credentials from **AWS Secrets Manager** rather than plain env vars.

## Configuration

All secrets and endpoints come from environment variables (see `application.properties`):

| Variable | Description |
|---|---|
| `OPENAI_API_KEY` | OpenAI API key |
| `DB_HOST` | RDS/Aurora endpoint hostname |
| `DB_NAME` | Database name |
| `DB_USER` | Database username |
| `DB_PASSWORD` | Database password |

> **Note:** the embedding dimension (`spring.ai.vectorstore.pgvector.dimensions=1536`) must match the embedding model. Switching to `text-embedding-3-large` (3072) requires recreating the `vector_store` table.

## Run

```bash
# PowerShell
$env:OPENAI_API_KEY="sk-..."
$env:DB_HOST="my-instance.abc123.us-east-1.rds.amazonaws.com"
$env:DB_NAME="ragdb"; $env:DB_USER="postgres"; $env:DB_PASSWORD="..."

.\mvnw.cmd spring-boot:run
```

For a quick offline check you can point at a local pgvector container instead of RDS:
```bash
docker run -d --name pgvector -p 5432:5432 \
  -e POSTGRES_DB=ragdb -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=secret \
  pgvector/pgvector:pg16
```
(then set `DB_HOST=localhost` and remove `?sslmode=require` from the datasource URL for local plaintext).

## Usage

Ingest a document:
```bash
curl -F "file=@sample.pdf" http://localhost:8080/api/documents
# -> {"filename":"sample.pdf","chunksStored":42,"skipped":false}
```

Ask a question:
```bash
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: text/plain" \
  -d "What is the summary of the sample document?"
```

## Build & test

```bash
.\mvnw.cmd clean package     # build the jar
.\mvnw.cmd test              # run tests
```
