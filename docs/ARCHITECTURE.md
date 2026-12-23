# Spring AI Travel Assistant - Architecture

> **Product context:** Wanderly Travel is a fictional travel agency, and Wanda is its AI-assisted virtual travel concierge.  
> **Status:** Demo / learning application  
> **Runtime:** Java 21, Spring Boot 4.2.1, Spring AI 2.1.1

## 1. Executive summary

The application is a modular monolith with a browser UI and REST API. Spring AI services demonstrate chat, streaming, prompt templates, structured output, tool calling, conversation memory, embeddings, and RAG.

```mermaid
flowchart LR
    Traveller["👤 Traveller"] --> UI["🌐 Browser UI\nVanilla HTML/CSS/JavaScript"]
    UI --> API["Spring Boot REST API\nPort 8081"]
    API --> Chat["Chat & Streaming"]
    API --> Plan["Structured Planner"]
    API --> Tools["Tool Agent"]
    API --> Memory["Conversation Memory"]
    API --> RAG["RAG & Embeddings"]

    Chat --> Model["AI Model"]
    Plan --> Model
    Tools --> Model
    Memory --> Model
    RAG --> Model
    RAG --> Vector["SimpleVectorStore\nIn-memory vectors"]
    Tools --> Booking["Sample Booking Store"]

    Model -. "Ollama / OpenAI / Anthropic" .-> Provider["Configured AI Provider"]

    classDef user fill:#e8f4ff,stroke:#2f73b8,stroke-width:2px;
    classDef app fill:#eefaf2,stroke:#25854a,stroke-width:2px;
    classDef ai fill:#fff3df,stroke:#c77700,stroke-width:2px;
    classDef data fill:#f5efff,stroke:#7451b7,stroke-width:2px;
    class Traveller,UI user;
    class API,Chat,Plan,Tools,Memory app;
    class RAG,Model,Provider ai;
    class Vector,Booking data;
```

## 2. System context

| Element | Responsibility |
|---|---|
| Browser UI | Presents feature-specific screens and calls REST endpoints. |
| Spring Boot application | Validation, REST routing, feature orchestration, error mapping, and health endpoints. |
| AI provider | Generates chat text, structured content, embeddings, and tool decisions. |
| SimpleVectorStore | Stores document vectors and performs cosine similarity searches in memory. |
| Chat memory | Keeps the latest 20 messages per conversation in memory. |
| Booking repository | Provides deterministic fictional booking data and tools. |

External systems are intentionally replaceable. Services depend primarily on Spring AI interfaces such as `ChatClient`, `ChatMemory`, `EmbeddingModel`, and `VectorStore`.

## 3. Component architecture

```mermaid
flowchart TB
    subgraph Presentation["Presentation"]
        Web["Static Web UI"]
        Rest["REST Controllers"]
    end

    subgraph Domain["Application Services"]
        Chat["ChatService"]
        Planner["TripPlannerService"]
        Agent["AgentService"]
        Memory["MemoryChatService"]
        Rag["RagService"]
        Knowledge["KnowledgeBase"]
    end

    subgraph SpringAI["Spring AI Infrastructure"]
        Client["ChatClient"]
        Advisor["Advisors\nLogger / Memory / RAG"]
        Tools["TravelTools"]
        MemoryStore["InMemoryChatMemoryRepository"]
        Vector["SimpleVectorStore"]
    end

    subgraph Providers["Model Providers"]
        Ollama["Ollama"]
        OpenAI["OpenAI"]
        Anthropic["Anthropic"]
    end

    Web --> Rest
    Rest --> Chat & Planner & Agent & Memory & Rag
    Chat --> Client
    Planner --> Client
    Agent --> Client & Tools
    Memory --> Advisor & MemoryStore
    Rag --> Advisor & Vector
    Knowledge --> Vector
    Client --> Advisor
    Advisor --> Providers
    Client --> Providers

    classDef presentation fill:#e8f4ff,stroke:#2f73b8;
    classDef domain fill:#eefaf2,stroke:#25854a;
    classDef infra fill:#fff3df,stroke:#c77700;
    classDef provider fill:#f5efff,stroke:#7451b7;
    class Web,Rest presentation;
    class Chat,Planner,Agent,Memory,Rag,Knowledge domain;
    class Client,Advisor,Tools,MemoryStore,Vector infra;
    class Ollama,OpenAI,Anthropic provider;
```

## 4. Runtime request flows

### 4.1 Chat and streaming

```mermaid
sequenceDiagram
    actor Traveller
    participant UI as Browser
    participant Controller as ChatController
    participant Service as ChatService
    participant Client as ChatClient
    participant Provider as AI Provider

    Traveller->>UI: Enter message
    UI->>Controller: POST /api/chat or GET /stream
    Controller->>Service: ask(message) / stream(message)
    Service->>Client: prompt + system prompt
    Client->>Provider: Chat completion
    Provider-->>Client: Text / token stream
    Client-->>Service: Response or Flux
    alt Normal response
        Service-->>UI: Reply and token metadata
    else Streaming response
        Service-->>UI: SSE token events
    end
```

### 4.2 Structured itinerary planning

```mermaid
flowchart LR
    Request["Destination, days, interests"] --> Prompt["Build parameterized prompt"]
    Prompt --> Schema["Append JSON output schema"]
    Schema --> Model["Chat model"]
    Model --> Parse["BeanOutputConverter / Jackson"]
    Parse --> Output["TripPlan or DestinationIdea[]"]

    classDef step fill:#eefaf2,stroke:#25854a;
    class Request,Prompt,Schema,Model,Parse,Output step;
```

### 4.3 Tool calling agent

```mermaid
sequenceDiagram
    actor Traveller
    participant Agent as AgentService
    participant Model as AI Model
    participant Recorder as ToolCallRecorder
    participant Tools as TravelTools

    Traveller->>Agent: Natural-language request
    Agent->>Model: Prompt + tool schemas
    loop Model-driven tool selection
        Model->>Tools: findBooking / weather / date / currency
        Tools->>Recorder: Record tool call
        Tools-->>Model: Structured tool result
    end
    Model-->>Agent: Final natural-language answer
    Agent->>Recorder: Drain recorded calls
    Agent-->>Traveller: Reply + tool-call trace
```

Available tools:

- `getCurrentDate`
- `findBooking`
- `getWeatherForecast`
- `convertCurrency`

### 4.4 RAG pipeline

```mermaid
flowchart LR
    subgraph Ingestion["Startup / Reload"]
        Files["knowledge/*.md"] --> Read["TextReader"]
        Read --> Split["TokenTextSplitter\n120-token chunks"]
        Split --> Embed["EmbeddingModel"]
        Embed --> Store["SimpleVectorStore"]
    end

    subgraph Query["Ask a policy question"]
        Question["User question"] --> QEmbed["EmbeddingModel"]
        QEmbed --> Search["Top 3 vector search"]
        Store --> Search
        Search --> Context["Retrieved source chunks"]
        Context --> Prompt["Question + grounded context"]
        Prompt --> Answer["Chat model"]
        Answer --> Sources["Answer + source text + score"]
    end
```

### 4.5 Conversation memory

```mermaid
sequenceDiagram
    participant User
    participant Service as MemoryChatService
    participant Advisor as MessageChatMemoryAdvisor
    participant Memory as InMemoryChatMemoryRepository
    participant Model as AI Model

    User->>Service: send(conversationId, message)
    Service->>Advisor: Apply conversation id
    Advisor->>Memory: Load up to 20 messages
    Memory-->>Advisor: Conversation history
    Advisor->>Model: History + new message
    Model-->>Advisor: Assistant reply
    Advisor->>Memory: Store user message and reply
    Advisor-->>User: Reply
```

## 5. API surface

| Area | Endpoints | Primary output |
|---|---|---|
| Chat | `POST /api/chat`, `POST /api/chat/destination`, `GET /api/chat/stream` | Text, metadata, SSE |
| Planner | `POST /api/planner/plan`, `POST /api/planner/ideas` | `TripPlan`, destination list |
| Agent | `POST /api/agent`, `GET /api/agent/bookings` | Answer, tool trace, bookings |
| Memory | `POST/GET/DELETE /api/conversations/{id}` | Reply or stored history |
| Knowledge | `POST/GET /api/knowledge`, `POST /api/knowledge/reload`, `GET /api/knowledge/search` | Answer, sources, chunk status |
| Embeddings | `POST /api/embeddings/similarity` | Dimensions and cosine score |
| Operations | `GET /actuator/health`, `GET /actuator/info` | Health and app information |

Request validation uses Jakarta Bean Validation and returns RFC 9457 problem details for invalid input. Provider outages, rejected credentials, and malformed structured replies are mapped to consistent HTTP errors.

## 6. Configuration and deployment

```mermaid
flowchart LR
    Config["Spring profiles + environment"] --> ProviderChoice["Chat / embedding model selection"]
    ProviderChoice --> Ollama["Default: Ollama\nqwen2.5:3b + nomic-embed-text"]
    ProviderChoice --> OpenAI["openai profile"]
    ProviderChoice --> Anthropic["anthropic profile"]
    OpenAI --> ChatAPI["OpenAI Chat"]
    OpenAI --> EmbedAPI["OpenAI Embeddings"]
    Anthropic --> Claude["Anthropic Chat"]
    Claude -. embeddings fallback .-> Ollama
```

| Profile | Chat | Embeddings |
|---|---|---|
| Default | Ollama | Ollama |
| `openai` | OpenAI | OpenAI |
| `anthropic` | Anthropic | Ollama |
| `openai,anthropic` | Anthropic | OpenAI |

The application is self-contained in a single JAR. It listens on port `8081` by default and serves the UI and APIs from the same process.

## 7. Data and state model

All conversational memory and vector data are ephemeral.

| State | Storage | Lifetime |
|---|---|---|
| Conversation messages | `InMemoryChatMemoryRepository` | Until clear or process restart |
| Document chunks and vectors | `SimpleVectorStore` | Until reload or process restart |
| Booking fixtures | `BookingRepository` | Process lifetime |
| Provider credentials | Environment variables | External configuration |
| Loaded source metadata | `KnowledgeBase` collections | Process lifetime |

### Production evolution

- Replace in-memory chat memory with JDBC or another `ChatMemoryRepository`.
- Replace `SimpleVectorStore` with PGvector, Redis, Elasticsearch, Chroma, or another vector store.
- Move deterministic sample data to a relational or managed booking service.
- Add authentication, authorization, tenant isolation, audit logging, encryption, and secret management.

## 8. Quality and operational characteristics

| Concern | Current implementation |
|---|---|
| Testing | JUnit, AssertJ, Mockito, MockMvc, Surefire, Failsafe |
| Offline verification | Fake chat and embedding models; no real provider required |
| Retries | Maximum 2 attempts, short exponential backoff |
| Observability | Simple logger advisor and health endpoints |
| Streaming | Reactor `Flux` and Server-Sent Events |
| Error handling | Central `RestControllerAdvice` and problem details |
| Build | Maven executable Spring Boot JAR |

Capacity is currently limited by process memory and local model throughput. CPU-only Ollama models may take from seconds to minutes for complex requests.

## 9. Security and responsible-AI boundaries

- The demo has no authentication or authorization.
- Provider API keys must come from environment variables, never source files.
- Model output is not a guarantee of factual accuracy.
- Travel, weather, currency, insurance, cancellation, and booking data are fictional or illustrative.
- RAG content is the policy source of truth within the demo, while tool calls and structured output remain model-mediated.
- Production use needs prompt-injection controls, PII minimization, moderation, audit trails, and human escalation.
