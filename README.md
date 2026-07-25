# RAG Document Q&A System

A Retrieval-Augmented Generation (RAG) system built with Spring Boot, PostgreSQL/pgvector, Google Gemini, and Groq.

Upload PDF documents and ask questions — the AI answers **only from your documents**, with source citations.

## Tech Stack

- **Backend**: Java 17, Spring Boot 3.3
- **Database**: PostgreSQL 16 + pgvector extension
- **AI**: Google Gemini API (embeddings) + Groq API (chat, OpenAI-compatible)
- **PDF Parsing**: Apache PDFBox

## How It Works

### Upload Flow
```
PDF → Parse Text → Split into Chunks → Generate Embeddings → Store in PostgreSQL
```

### Query Flow
```
Question → Generate Embedding → Find Similar Chunks (pgvector) → Build Prompt → AI Answer
```

## Setup

### Prerequisites
- Java 17+
- Docker (for PostgreSQL)
- Gemini API key ([get one here](https://aistudio.google.com/apikey)) — used for embeddings
- Groq API key ([get one here](https://console.groq.com/keys)) — used for chat

### 1. Start the database
```bash
docker-compose up -d
```

### 2. Set your API keys

**Gemini** (embeddings) is read from the `GEMINI_API_KEY` environment variable:
```bash
# Windows PowerShell
$env:GEMINI_API_KEY="your-gemini-key-here"

# Linux/Mac
export GEMINI_API_KEY="your-gemini-key-here"
```

**Groq** (chat) is read directly from `ai.groq.api-key` in `application.yml` —
replace `PASTE_YOUR_GROQ_KEY_HERE` with your actual key.

### 3. Run the application
```bash
./mvnw spring-boot:run
```

### 4. Test it!

Upload a PDF:
```bash
curl -X POST http://localhost:8080/api/documents/upload -F "file=@your-document.pdf"
```

Ask a question:
```bash
curl -X POST http://localhost:8080/api/ask \
  -H "Content-Type: application/json" \
  -d '{"question": "What is the main topic of this document?", "documentId": 1}'
```

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/documents/upload` | Upload a PDF |
| GET | `/api/documents` | List all documents |
| POST | `/api/ask` | Ask a question |
| GET | `/api/test-embedding` | Test the Gemini embedding call in isolation |
| GET | `/api/health` | Health check |

## Project Structure

```
src/main/java/com/alaa/ragdocs/
├── controller/
│   └── RagController.java      # REST API endpoints
├── dto/
│   ├── QuestionRequest.java     # Request body for questions
│   └── AnswerResponse.java      # Response body with answer
├── entity/
│   ├── Document.java            # Document metadata
│   └── DocumentChunk.java       # Text chunks + embeddings
├── repository/
│   ├── DocumentRepository.java
│   └── DocumentChunkRepository.java  # ⭐ pgvector similarity search
├── service/
│   ├── PdfParserService.java    # PDF → text
│   ├── ChunkingService.java     # Text → chunks
│   ├── EmbeddingService.java    # Text → vectors (Gemini API)
│   ├── AiChatService.java       # Context + question → answer (Groq API)
│   └── RagService.java          # Orchestrates everything
└── RagDocsApplication.java
```

## Next Steps (Phase 2)

- [ ] React frontend with chat UI
- [ ] Support for .txt and .docx files
- [ ] Conversation history (multi-turn Q&A)
- [ ] Better chunking (sentence-aware splitting)
- [ ] Docker deployment to AWS
