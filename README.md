# PDF LLM Researcher

PDF LLM Researcher is a local full-stack application for exploring how retrieval-augmented generation (RAG) changes the answers an AI model gives about a document. Upload a PDF, ask a question, and compare a direct, no-RAG response with an answer grounded in relevant passages retrieved from that PDF.

The project demonstrates a complete document-question-answering workflow: PDF validation and text extraction, document chunking and vector indexing, filtered retrieval, local model inference, and an Angular interface for interacting with the results.

## Features

- **Compare RAG and no-RAG:** the no-RAG flow sends extracted PDF text directly to the model; it does not index the document or query the vector store.
- **Ask questions with RAG:** the RAG flow indexes PDF chunks and retrieves relevant context from the selected document before generating an answer.
- **Run models locally:** Ollama provides the chat and embedding models without requiring a hosted AI API.
- **View answers and sources:** the research interface presents model responses and the retrieved source passages.
- **Start the full stack with Docker Compose:** the UI, API, vector database, and model runtime are configured together.

## Technology stack

| Area | Technologies |
| --- | --- |
| Frontend | Angular 21, TypeScript, RxJS |
| Backend | Java 25, Spring Boot 4.2.1, Spring AI 2.1.1 |
| Vector storage | PostgreSQL, pgvector |
| Local AI | Ollama, `llama3.2:3b`, `nomic-embed-text` |
| Runtime | Docker, Docker Compose |

## Run locally with Docker

### Requirements

- Docker Desktop or Docker Engine with the Docker Compose plugin.
- A few gigabytes of free disk space for the Ollama models. The first startup also needs internet access to download container images and models.

### Start the application

From the project root, build and start the complete stack:

```bash
docker compose up --build -d
```

On the first run, Docker Compose downloads `llama3.2:3b` and `nomic-embed-text`. Model setup can take several minutes. Check the service status and, if needed, follow the backend startup logs:

```bash
docker compose ps
docker compose logs -f backend
```

When startup is complete, open **http://127.0.0.1:4200** in your browser.

Stop the containers with:

```bash
docker compose down
```

The PostgreSQL and Ollama data volumes are retained when the stack is stopped this way.

## Local-only scope

This application is intended for local use and has no authentication. The UI is published on loopback, while the backend is available to the UI over the private Docker Compose network. Do not expose the application to a shared network or use this configuration in production. Uploaded documents and model output should be treated as untrusted input.