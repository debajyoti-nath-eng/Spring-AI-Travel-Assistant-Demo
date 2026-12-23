# Spring AI Travel Assistant Demo

A small **Spring Boot 4.2 + Spring AI 2.1** application that shows the main Spring AI features around one
theme: *Wanda*, the virtual assistant of **Wanderly Travel**, a fictional travel agency. It has REST endpoints
and a one-page web UI with a tab per feature:

* `ChatClient` fluent API, system prompt, prompt templates and **streaming** (server-sent events)
* **structured output**: replies mapped to Java records
* **tool calling** with `@Tool` methods (bookings, weather, today's date, currency)
* **chat memory** with `MessageChatMemoryAdvisor`
* **embeddings**, a vector store and **RAG** over four sample policy documents

It runs fully on your own machine with a free local model through [Ollama](https://ollama.com). No API key is
needed; OpenAI and Anthropic can be switched on with a Spring profile. The tests do not need any model, so
`mvn verify` passes offline.

![Tool calling](docs/screenshots/tool-calling.jpg)

## Architecture and business documentation

- [Architecture](docs/ARCHITECTURE.md) - system context, components, runtime flows, API, state, deployment, and quality characteristics.
- [Business overview](docs/BUSINESS.md) - product goals, personas, customer journeys, business rules, scope, risks, and rollout roadmap.

## Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Java (built and tested with JDK 21 LTS) | 21 |
| Framework | Spring Boot (Spring Framework 7.1, embedded Tomcat 11) | 4.2.1 |
| AI framework | Spring AI (`spring-ai-bom`) | 2.1.1 |
| Default model provider | Ollama, run locally (tested with Ollama 0.40 in a Podman container) | `qwen2.5:3b` chat, `nomic-embed-text` embeddings |
| Optional providers | OpenAI and Anthropic through their Spring AI starters (official Java SDKs) | openai-java 4.101, anthropic-java 3.18 |
| Vector store | `SimpleVectorStore` (in memory) | Spring AI 2.1.1 |
| JSON | Jackson 3 (`tools.jackson`) | 3.1.9 |
| Web UI | Plain HTML, CSS and JavaScript served from `src/main/resources/static` | - |
| Tests | JUnit Jupiter, AssertJ, Mockito (`@MockitoBean`), MockMvc; Surefire + Failsafe | 6.1.3 / 5.24 |
| Build | Maven | 3.9.11 |

The versions are the latest stable releases on Maven Central as of December 2026.

## Quick start

You need JDK 21 or newer, Maven 3.9 or newer and Ollama.

### 1. Start Ollama and pull the two models

Either install Ollama natively (`winget install Ollama.Ollama` on Windows, or see ollama.com) and run:

```bash
ollama pull qwen2.5:3b
ollama pull nomic-embed-text
```

or run it in a container with Podman (or Docker):

```bash
podman run -d --name ollama -p 11434:11434 -v ollama-models:/root/.ollama docker.io/ollama/ollama
podman exec ollama ollama pull qwen2.5:3b
podman exec ollama ollama pull nomic-embed-text
```

`qwen2.5:3b` (1.9 GB) is small enough for a laptop CPU and supports tool calling. Any other Ollama chat model
with tool support works too: set `OLLAMA_CHAT_MODEL`, for example `qwen2.5:7b` or `llama3.1:8b`, for better
answers. `OLLAMA_BASE_URL` changes the address (default `http://localhost:11434`).

### 2. Run the application

```bash
git clone https://github.com/debajyoti-nath-eng/Spring-AI-Travel-Assistant-Demo.git
cd Spring-AI-Travel-Assistant-Demo
mvn spring-boot:run
```

Open <http://localhost:8081/>. Port 8081 is the default because 8080 is often taken (by Jenkins, for example);
choose another with `-Dspring-boot.run.arguments=--server.port=8090`. At startup the application embeds the
documents in `src/main/resources/knowledge` into the vector store (a few seconds).

On a CPU, answers take from a few seconds (chat, embeddings) to a minute or more (structured trip plans, tool
calls with two steps). Streaming shows the first words almost at once.

### 3. Build and test

```bash
mvn verify
```

runs 36 unit and web tests plus 3 integration tests that start the server on a random port. None of them calls a
real model, so this works without Ollama and without network access. It also builds
`target/spring-ai-travel-assistant-1.0.0.jar`, which runs with `java -jar`.

## Switching the model provider

All three provider starters are on the classpath. The properties `spring.ai.model.chat` and
`spring.ai.model.embedding` choose which one is active, and two Spring profiles set them:

| Profile | Chat | Embeddings | Needs |
|---|---|---|---|
| *(none)* | Ollama | Ollama | Ollama running locally |
| `openai` | OpenAI | OpenAI | environment variable `OPENAI_API_KEY` |
| `anthropic` | Anthropic (Claude) | Ollama (Anthropic has no embedding model) | `ANTHROPIC_API_KEY` and Ollama |
| `openai,anthropic` | Anthropic | OpenAI | both keys |

```powershell
$env:OPENAI_API_KEY = "<your key>"      # PowerShell; use export in bash
mvn spring-boot:run "-Dspring-boot.run.profiles=openai"
```

The keys are read from the environment only (`application-openai.properties`,
`application-anthropic.properties`). Never write a key into a properties file: this repository is public.
Each starter uses its default model unless you set `spring.ai.openai.chat.options.model` or
`spring.ai.anthropic.chat.options.model`. A wrong or missing key gives a `502 Model request rejected` reply with
the provider's message.

## Features and where to find them

| Feature | What to look at | File |
|---|---|---|
| Auto-configured `ChatClient.Builder`, default system prompt from a resource, logger advisor | `chatClient(...)` bean | [`config/AiConfig.java`](src/main/java/com/example/travel/config/AiConfig.java), [`prompts/system.st`](src/main/resources/prompts/system.st) |
| Simple call with `call().chatResponse()`: text, model name and token usage | `ask` | [`chat/ChatService.java`](src/main/java/com/example/travel/chat/ChatService.java) |
| Prompt template from a `.st` file with parameters | `describeDestination` | `ChatService.java`, [`prompts/destination.st`](src/main/resources/prompts/destination.st) |
| Streaming with `stream().content()` as server-sent events | `stream` | `ChatService.java`, [`chat/ChatController.java`](src/main/java/com/example/travel/chat/ChatController.java) |
| Structured output to a record: `entity(TripPlan.class)`, `@JsonPropertyDescription` | `plan` | [`planner/TripPlannerService.java`](src/main/java/com/example/travel/planner/TripPlannerService.java), [`TripPlan.java`](src/main/java/com/example/travel/planner/TripPlan.java) |
| Structured output to a generic list: `entity(new ParameterizedTypeReference<List<...>>() {})` | `suggest` | `TripPlannerService.java` |
| Per-request options (`temperature`) | `.options(ChatOptions.builder()...)` | `TripPlannerService.java` |
| Tool calling: `@Tool` / `@ToolParam`, `tools(...)` per request | four tools | [`tools/TravelTools.java`](src/main/java/com/example/travel/tools/TravelTools.java), [`tools/AgentService.java`](src/main/java/com/example/travel/tools/AgentService.java) |
| Chat memory: `MessageWindowChatMemory`, `MessageChatMemoryAdvisor`, `ChatMemory.CONVERSATION_ID` | `send`, `history`, `clear` | [`memory/MemoryChatService.java`](src/main/java/com/example/travel/memory/MemoryChatService.java), `AiConfig.java` |
| `ChatClient.mutate()`: a variant of the shared client with an extra default advisor | constructor | `MemoryChatService.java` |
| RAG ingestion (ETL): `TextReader`, `TokenTextSplitter`, `VectorStore.add` | `reload` | [`rag/KnowledgeBase.java`](src/main/java/com/example/travel/rag/KnowledgeBase.java) |
| RAG query: `QuestionAnswerAdvisor`, retrieved documents from the advisor context | `ask` | [`rag/RagService.java`](src/main/java/com/example/travel/rag/RagService.java) |
| Similarity search alone, and embeddings with cosine similarity | `search`, `similarity` | `RagService.java` |
| Errors from the provider as RFC 9457 problem details; Spring AI retry settings | handler, `spring.ai.retry.*` | [`web/ApiExceptionHandler.java`](src/main/java/com/example/travel/web/ApiExceptionHandler.java), [`application.properties`](src/main/resources/application.properties) |
| Provider chosen by configuration only (`spring.ai.model.*`) | properties | `application*.properties` |
| Testing without a model: fake `ChatModel` / `EmbeddingModel`, `@MockitoBean` | tests | [`src/test`](src/test/java/com/example/travel) |

## REST endpoints

| Method and path | Body or parameters | Returns |
|---|---|---|
| `POST /api/chat` | `{"message": "..."}` | `{"reply", "model", "promptTokens", "completionTokens"}` |
| `GET /api/chat/stream?message=...` | | `text/event-stream`: `token` events `{"text": "..."}`, then `done` (or `error`) |
| `POST /api/chat/destination` | `{"city": "Lisbon", "style": "food", "days": 3}` | `{"text": "..."}` |
| `POST /api/planner/plan` | `{"destination": "Kyoto", "days": 3, "interests": "temples"}` | `TripPlan` JSON |
| `POST /api/planner/ideas` | `{"preference": "quiet beaches", "count": 3}` | `[{"destination", "why"}]` |
| `POST /api/agent` | `{"message": "Weather on my booking WT-1001?"}` | `{"reply", "toolCalls": [...]}` |
| `GET /api/agent/bookings` | | the four sample bookings (WT-1001 to WT-1004) |
| `POST /api/conversations/{id}/messages` | `{"message": "..."}` | `{"reply": "..."}` |
| `GET /api/conversations/{id}` | | stored messages `[{"role", "text"}]` |
| `DELETE /api/conversations/{id}` | | 204 |
| `POST /api/knowledge/ask` | `{"question": "..."}` | `{"answer", "sources": [{"source", "score", "text"}]}` |
| `GET /api/knowledge/search?q=...&topK=3` | | retrieved chunks, no chat model involved |
| `GET /api/knowledge`, `POST /api/knowledge/reload` | | loaded files and chunk count |
| `POST /api/embeddings/similarity` | `{"a": "...", "b": "..."}` | `{"dimensions", "cosine"}` |
| `GET /actuator/health` | | `{"status": "UP"}` |

Invalid input gives `400` with a problem detail. If the model cannot be reached the reply is `503` with a hint
("Is Ollama running...?") after two quick attempts; a rejected request (for example a wrong API key) gives `502`.

## Sample outputs

Recorded with `qwen2.5:3b` on a CPU. A small model gives useful but not always accurate answers (see *Notes*).

```text
POST /api/agent  {"message": "I have booking WT-1001. What weather can I expect on my departure day?"}
{"reply": "On your departure day, March 12, 2027, in Lisbon, you can expect sunny weather with a minimum
           temperature of 14°C and a maximum of 21°C.",
 "toolCalls": ["findBooking(WT-1001)", "getWeatherForecast(Lisbon, 2027-03-12)"]}

POST /api/agent  {"message": "How much is 1275.50 EUR in Icelandic kronur?"}
{"reply": "1275.50 EUR is approximately 191325.00 ISK.", "toolCalls": ["convertCurrency(1275.5, EUR, ISK)"]}

POST /api/knowledge/ask  {"question": "How much does an extra checked bag cost?"}
{"answer": "The cost of an extra checked bag is 45 EUR when added online at least 48 hours before departure.
            If added at the airport, it costs 70 EUR.",
 "sources": [{"source": "baggage-policy.md", "score": 0.675, "text": "# Wanderly Travel baggage policy ..."}, ...]}

POST /api/conversations/t1/messages  {"message": "Hi, I am Priya and I want to visit Japan in spring."}
POST /api/conversations/t1/messages  {"message": "What is my name and where do I want to go?"}
{"reply": "Your name is Priya and you want to visit Japan in spring."}
POST /api/conversations/other/messages  {"message": "What is my name?"}
{"reply": "I'm Wanda, your virtual travel assistant. What's your name? ..."}

POST /api/embeddings/similarity  {"a": "Can I bring my skis on the plane?",
                                  "b": "Sports equipment counts as an extra checked bag."}   -> {"dimensions": 768, "cosine": 0.507}
                                 {"a": "Can I bring my skis on the plane?", "b": "Miles expire after 24 months."} -> {"cosine": 0.336}

GET /api/chat/stream?message=Say hello in five words
event:token
data: {"text":"Hello"}

event:token
data: {"text":","}
...
event:done
data: {"text":""}
```

## Screenshots

| | |
|---|---|
| ![Chat and streaming](docs/screenshots/chat-streaming.jpg) | ![Prompt template](docs/screenshots/prompt-template.jpg) |
| ![Structured output](docs/screenshots/structured-output.jpg) | ![Tool calling](docs/screenshots/tool-calling.jpg) |
| ![Chat memory](docs/screenshots/chat-memory.jpg) | ![RAG](docs/screenshots/rag.jpg) |

## Project layout

```text
src/main/java/com/example/travel
├── TravelAssistantApplication.java
├── config/AiConfig.java              ChatClient, ChatMemory, VectorStore and Clock beans
├── chat/                             ChatClient basics, prompt template, streaming
│   ├── ChatService.java
│   └── ChatController.java           /api/chat, /api/chat/destination, /api/chat/stream
├── planner/                          structured output
│   ├── TripPlan.java, DestinationIdea.java
│   ├── TripPlannerService.java
│   └── PlannerController.java        /api/planner/*
├── tools/                            tool calling
│   ├── TravelTools.java              the @Tool methods
│   ├── Booking.java, BookingRepository.java   sample data
│   ├── ToolCallRecorder.java         lists the tools called, for the UI
│   ├── AgentService.java
│   └── AgentController.java          /api/agent
├── memory/                           chat memory
│   ├── MemoryChatService.java
│   └── MemoryController.java         /api/conversations/{id}
├── rag/                              embeddings and RAG
│   ├── KnowledgeBase.java            loads knowledge/*.md into the vector store
│   ├── RagService.java
│   └── RagController.java            /api/knowledge/*, /api/embeddings/similarity
└── web/ApiExceptionHandler.java      provider errors as problem details

src/main/resources
├── application.properties            Ollama defaults, provider selection, retry
├── application-openai.properties     profile "openai"
├── application-anthropic.properties  profile "anthropic"
├── prompts/system.st, destination.st
├── knowledge/                        4 fictional policy documents used for RAG
└── static/                           index.html, app.js, app.css

src/test/java/com/example/travel
├── support/                          FakeChatModel, FakeEmbeddingModel, TestClients
├── chat/, planner/, tools/, memory/, rag/   unit tests per feature (no Spring context)
├── web/ApiWebTest.java               full context, models replaced with @MockitoBean, MockMvc
└── TravelAssistantAppIT.java         real server on a random port, fake models, HTTP client
```

## Tests

No test calls a real model:

* **Unit tests** build a `ChatClient` on `FakeChatModel`, which returns scripted replies and records every
  `Prompt`. They check what Spring AI actually sends: the system prompt, the filled template, the JSON format
  instructions of structured output, the tool definitions (name, description, JSON schema), the earlier
  messages added by the memory advisor, and the document text added by `QuestionAnswerAdvisor`.
* **RAG** is tested end to end with the real documents, a real `SimpleVectorStore` and `FakeEmbeddingModel`, a
  bag-of-words embedding that runs offline.
* **`ApiWebTest`** loads the whole application with `@MockitoBean ChatModel` and `EmbeddingModel` and checks
  the endpoints, validation and the error mapping (unreachable model, invalid JSON reply).
* **`TravelAssistantAppIT`** (Failsafe) starts the server and reads the server-sent event stream over HTTP.

Note for mocks: Spring AI 2 asks the `ChatModel` for its default options and copies them per request. A Mockito
mock returns `null`, so the tests stub `getOptions()` with `ToolCallingChatOptions.builder().build()`.

## Notes

* **Small models make mistakes.** `qwen2.5:3b` follows the JSON format and calls tools well, but its general
  knowledge is weak (it once recommended tulip fields in November). RAG answers are much better because the facts
  are in the prompt. Writing the documents as short lists, as in `cancellation-and-refunds.md`, also helps small
  models. Use a larger Ollama model or a cloud provider for better answers.
* **Retry.** Spring AI retries failed model calls 10 times with a backoff of up to 3 minutes by default, so a
  request hangs for minutes when Ollama is not running. This demo sets `spring.ai.retry.max-attempts=2`.
* **Startup without a model.** If the embedding model is not reachable at startup, the application still starts
  with an empty knowledge base and logs a warning; `POST /api/knowledge/reload` loads it later.
* **Jackson 3.** Spring Boot 4 uses Jackson 3 (`tools.jackson.*`); the annotations such as
  `@JsonPropertyDescription` are still in `com.fasterxml.jackson.annotation`.
* **Validation.** The controllers do not use `@Validated`, so constraint annotations on `@PathVariable` and
  `@RequestParam` are handled by Spring MVC's built-in method validation and give `400`, not `500`.
* **Persistent data.** Chat memory and the vector store live in memory and are lost on restart. For persistence
  use a JDBC `ChatMemoryRepository` and a vector store such as PGvector (`spring-ai-starter-vector-store-pgvector`);
  the services only use the `ChatMemory` and `VectorStore` interfaces, so no service code changes.
* Wanderly Travel, its bookings, policies, weather and exchange rates are invented for this demo.

## License

[MIT](LICENSE)
