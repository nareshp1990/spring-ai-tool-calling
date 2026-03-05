# Spring AI Tool Calling - Learning Guide

A hands-on project covering all Spring AI tool calling concepts using **OpenAI** (or any OpenAI-compatible endpoint) and **local Ollama**.

---

## What is Tool Calling?

Tool calling lets an AI model invoke your Java methods to retrieve data or take actions. The model never calls your code directly — Spring AI intercepts the model's tool-call request, runs your method, and sends the result back.

```
User question
    ↓
AI Model (decides which tool to call and with what args)
    ↓
Spring AI (executes your Java method)
    ↓
Tool result sent back to model
    ↓
Model formulates final response
    ↓
User gets answer
```

---

## Tech Stack

| | |
|---|---|
| Spring Boot | 4.0.3 |
| Spring AI | 2.0.0-M2 |
| Java | 21 |
| Models | OpenAI-compatible + Ollama |

---

## Setup

### Prerequisites

- Java 21
- Maven (included via `mvnw`)
- An OpenAI API key **or** a local OpenAI-compatible server (e.g. Docker Model Runner)
- Ollama for local model testing

### Ollama Setup

```bash
brew install ollama
ollama pull mistral        # recommended for tool calling
# or
ollama pull qwen2.5        # best tool calling quality at ~5GB
ollama serve               # starts at http://localhost:11434
```

> **Which Ollama models support tool calling?**
> `qwen3`, `qwen2.5`, `llama3.1`, `llama3.2`, `llama3.3`, `mistral-nemo`, `granite3.2`
> Full list: [ollama.com/search?c=tools](https://ollama.com/search?q=&c=tools)
>
> **Tip:** `llama3.2` (2B) is the smallest but may send malformed tool arguments.
> `qwen2.5` or `mistral` follow JSON schemas more reliably.

### Configuration (`application.yaml`)

```yaml
spring:
  ai:
    openai:
      api-key: ${OPENAI_API_KEY:your-key}
      base-url: http://localhost:12434/engines   # Docker Model Runner (OpenAI-compatible)
      chat.options.model: ai/llama3.2:latest
    ollama:
      base-url: http://localhost:11434
      chat.options.model: mistral:latest
```

### Run

```bash
export OPENAI_API_KEY=sk-your-key-here

JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home \
  ./mvnw spring-boot:run
```

All REST endpoints accept `?provider=openai` (default) or `?provider=ollama`.

---

## Project Structure

```
src/main/
├── java/com/example/ai/
│   ├── config/
│   │   ├── AiConfig.java              # ChatClient beans + LoggingToolCallingManager bean
│   │   ├── ChatClientProvider.java    # Selects model via ?provider= param
│   │   ├── FunctionBeansConfig.java   # @Bean-registered ToolCallback examples
│   │   └── ToolExceptionConfig.java   # Custom ToolExecutionExceptionProcessor (opt-in)
│   │
│   ├── advisor/
│   │   └── LoggingToolCallingManager.java  # Logs every tool call before/after
│   │
│   ├── tools/                         # @Tool-annotated classes
│   │   ├── DateTimeTools.java         # Concept 1 – Basic @Tool
│   │   ├── WeatherTools.java          # Concept 2 – @ToolParam
│   │   ├── CustomerTools.java         # Concept 3 – ToolContext
│   │   ├── SearchTools.java           # Concept 4 – returnDirect
│   │   ├── CalculatorTools.java       # Concept 5 – Error handling
│   │   └── StockTools.java            # Concept 6 – Multiple @Tool methods
│   │
│   ├── function/
│   │   └── WeatherFunction.java       # Concept 7 – Function<> for FunctionToolCallback
│   │
│   ├── model/                         # Records used by tools
│   │   ├── WeatherInfo.java
│   │   ├── WeatherRequest.java
│   │   ├── Customer.java
│   │   └── StockInfo.java
│   │
│   └── controller/                    # REST endpoints
│       ├── DateTimeController.java     /api/datetime/**
│       ├── WeatherController.java      /api/weather/**
│       ├── CustomerController.java     /api/customer/**
│       ├── SearchController.java       /api/search/**
│       ├── CalculatorController.java   /api/calc/**
│       ├── FunctionToolController.java /api/function/**
│       ├── ManualToolController.java   /api/manual/**
│       └── MultiToolController.java    /api/multi/**
│
└── resources/
    ├── application.yaml
    └── logback-spring.xml             # File + console logging with rolling policy
```

---

## Concepts & Examples

All endpoints accept `?provider=openai` (default) or `?provider=ollama`.

---

### Concept 1 — Basic `@Tool` Annotation

> File: `tools/DateTimeTools.java`

Turn any Java method into an AI-callable tool with `@Tool`. The model reads the `description` to decide when to call it.

```java
@Tool(description = "Get the current date and time.")
public String getCurrentDateTime() {
    return LocalDateTime.now().toString();
}
```

**Test endpoints:**

```bash
# No params — model calls getCurrentDateTime()
GET /api/datetime/ask?q=What time is it now?

# Single param — model extracts the timezone
GET /api/datetime/ask?q=What time is it in Tokyo?

# Multiple params — model extracts both values
GET /api/datetime/ask?q=Convert 2024-01-15 09:00:00 from UTC to America/New_York

# Day info
GET /api/datetime/ask?q=What day of the week was Christmas 2023?

# With Ollama
GET /api/datetime/ask?q=What time is it now?&provider=ollama

# Default tools (registered at builder level, not per-request)
GET /api/datetime/default?q=What day is today?
```

---

### Concept 2 — `@ToolParam` (Required & Optional Parameters)

> File: `tools/WeatherTools.java`

`@ToolParam` adds descriptions and marks parameters as optional. Always mark truly optional params with `required = false` — otherwise the model may hallucinate values.

```java
@Tool(description = "Get current weather for a city.")
public WeatherInfo getCurrentWeather(
    @ToolParam(description = "City name, e.g. 'London', 'Tokyo'")
    String city,

    @ToolParam(required = false, description = "Temperature unit: 'celsius' or 'fahrenheit'")
    String unit) { ... }
```

**Test endpoints:**

```bash
# Required param only — model won't guess 'unit' (it's optional)
GET /api/weather/ask?q=What is the weather in London?

# Optional param provided
GET /api/weather/ask?q=Weather in Tokyo in fahrenheit?

# Multi-day forecast
GET /api/weather/ask?q=Give me a 5-day forecast for New York

# Compare two cities
GET /api/weather/ask?q=Compare weather between London and Tokyo

# Using ToolCallbacks.from() explicitly
GET /api/weather/callbacks?q=What is the weather in Paris?
```

---

### Concept 3 — `ToolContext` (Secure Server-Side Context)

> File: `tools/CustomerTools.java`

Inject server-controlled data (tenant ID, user role, auth tokens) into tools WITHOUT exposing it to the AI model. `ToolContext` is declared as the **last parameter** — Spring AI injects it automatically and keeps it out of the JSON schema.

```java
@Tool(description = "Look up a customer by ID.")
public Customer getCustomerById(Long id, ToolContext toolContext) {
    String tenantId = (String) toolContext.getContext().get("tenantId");
    // model provided 'id', YOUR code provided 'tenantId'
}
```

```java
// In controller — model cannot override these values
ChatClient.prompt(q)
    .tools(new CustomerTools())
    .toolContext(Map.of("tenantId", "acme", "userRole", "admin"))
    .call().content();
```

**Test endpoints:**

```bash
# Tenant 'acme' has customers 1, 2, 3
GET /api/customer/ask?q=List all our customers&tenant=acme&role=admin
GET /api/customer/ask?q=Get customer with ID 1&tenant=acme&role=admin

# Tenant 'globex' has customers 4, 5
GET /api/customer/ask?q=List all our customers&tenant=globex

# Cross-tenant isolation — customer 1 belongs to 'acme', not 'globex'
GET /api/customer/ask?q=Get customer 1&tenant=globex
# → RuntimeException: "Customer 1 not found in tenant 'globex'"

# Role-based data masking
GET /api/customer/ask?q=Get profile for customer 1&tenant=acme&role=admin  # shows email
GET /api/customer/ask?q=Get profile for customer 1&tenant=acme&role=user   # email hidden
```

---

### Concept 4 — `returnDirect` (Skip Model Post-Processing)

> File: `tools/SearchTools.java`

By default the tool result is sent back to the model which reformats it. With `returnDirect = true` the raw tool output goes straight to the caller — perfect for RAG where you want exact document text preserved.

```java
@Tool(description = "Search the knowledge base.", returnDirect = true)
public String searchKnowledgeBase(String query) {
    return exactDocumentText; // returned as-is, no model rewriting
}
```

**Test endpoints:**

```bash
# returnDirect = true → exact policy text returned, no paraphrasing
GET /api/search/knowledge?q=What is your refund policy?
GET /api/search/knowledge?q=How does shipping work?
GET /api/search/knowledge?q=How do I manage my account?

# returnDirect = false (default) → model reformats the product list
GET /api/search/products?q=Show me available laptops
GET /api/search/products?q=What phones do you have?
```

> **Key observation:** `/knowledge` returns the raw policy text. `/products` returns a nicely formatted conversational reply.

---

### Concept 5 — Error Handling

> File: `tools/CalculatorTools.java`, `config/ToolExceptionConfig.java`

When a tool throws a `RuntimeException`, Spring AI sends the exception message back to the model. The model then explains the error gracefully instead of crashing.

```java
@Tool(description = "Divide the first number by the second.")
public double divide(double firstNumber, double secondNumber) {
    if (secondNumber == 0) {
        throw new IllegalArgumentException("Cannot divide by zero.");
        // → sent back to model; model responds: "I can't divide by zero because..."
    }
    return firstNumber / secondNumber;
}
```

**Error handling options:**

| Approach | Behaviour |
|---|---|
| Default (`throw-exception-on-error=false`) | `RuntimeException` message → sent to model |
| `throw-exception-on-error=true` | All exceptions → thrown to caller |
| Custom `ToolExecutionExceptionProcessor` @Bean | Full control (see `ToolExceptionConfig.java`) |

**Test endpoints:**

```bash
# Happy path
GET /api/calc/ask?q=What is 15 plus 27?
GET /api/calc/ask?q=Multiply 8.5 by 12
GET /api/calc/ask?q=What is 2 to the power of 10?
GET /api/calc/ask?q=What is the average of 10, 20, 30, 40, 50?

# Error — RuntimeException message sent to model → model explains it
GET /api/calc/ask?q=Divide 10 by 0
GET /api/calc/ask?q=What is the average of 10, abc, 30?

# Tool chaining — model calls multiple tools in sequence
GET /api/calc/chain?q=What is (10 + 5) * 3, then divide by 9?
```

> **Tip on parameter naming:** Use descriptive names (`firstNumber`, `secondNumber`) instead of
> single letters (`a`, `b`). Parameter names become JSON schema field names — small local models
> follow descriptive schemas much more reliably.

---

### Concept 6 — Multiple `@Tool` Methods in One Class

> File: `tools/StockTools.java`

A single class can have many `@Tool` methods. Pass one instance and all methods register as tools.

```java
ChatClient.prompt(q)
    .tools(new StockTools())   // registers getStockPrice, getStockHistory, compareStocks
    .call().content();
```

---

### Concept 7 — `FunctionToolCallback` (Function<> as Tool)

> File: `function/WeatherFunction.java`, `controller/FunctionToolController.java`

Wrap a `Function<Request, Response>` with `FunctionToolCallback.builder()`. Spring AI generates the JSON schema from the **input record type**.

```java
public class WeatherFunction implements Function<WeatherRequest, WeatherInfo> {
    public WeatherInfo apply(WeatherRequest request) { ... }
}

ToolCallback weatherTool = FunctionToolCallback
    .builder("weatherLookup", new WeatherFunction())
    .description("Get weather for a city.")
    .inputType(WeatherRequest.class)   // schema generated from this record
    .build();

ChatClient.prompt(q).toolCallbacks(weatherTool).call().content();
```

**Test endpoints:**

```bash
GET /api/function/weather?q=What is the weather in Bangalore?
GET /api/function/weather?q=Weather in Mumbai in fahrenheit
```

---

### Concept 8 — `@Bean`-Registered `ToolCallback`

> File: `config/FunctionBeansConfig.java`, `controller/FunctionToolController.java`

Register `ToolCallback` as Spring beans for full DI support. Inject repositories, services, etc.

```java
@Bean
public ToolCallback currencyConverter() {
    return FunctionToolCallback.builder("currencyConverter", fn)
        .description("Convert currency.")
        .inputType(CurrencyRequest.class)
        .build();
}
```

**Test endpoints:**

```bash
GET /api/function/currency?q=Convert 100 USD to EUR
GET /api/function/currency?q=How much is 5000 INR in USD?
GET /api/function/coordinates?q=Weather at lat 51.5 lon -0.12
GET /api/function/all?q=Weather in Tokyo and convert 200 USD to EUR
```

---

### Concept 9 — User-Controlled Tool Execution Loop

> File: `controller/ManualToolController.java`

With `internalToolExecutionEnabled(false)` you own the loop — intercept every tool call for auditing, authorization, rate limiting, or custom retry logic.

```java
var chatOptions = ToolCallingChatOptions.builder()
    .toolCallbacks(tools)
    .internalToolExecutionEnabled(false)  // I take control
    .build();

Prompt prompt = new Prompt(question, chatOptions);
ChatResponse response = chatModel.call(prompt);

while (response.hasToolCalls()) {
    // intercept here: audit, authorize, rate-limit...
    ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response);
    prompt = new Prompt(result.conversationHistory(), chatOptions);
    response = chatModel.call(prompt);
}
```

**Test endpoints:**

```bash
# Framework-controlled (for comparison)
GET /api/manual/auto?q=What is 15 + 27?

# User-controlled — watch server logs for iteration output
GET /api/manual/controlled?q=What is 15 + 27?
GET /api/manual/controlled?q=What is the AAPL stock price and current time?
```

---

### Bonus — All Tools Combined

> File: `controller/MultiToolController.java`

```bash
GET /api/multi/ask?q=What time is it in London, weather there, and AAPL stock?
GET /api/multi/finance?q=What is 10% of the current MSFT stock price?
GET /api/multi/finance?q=How much would 50 AAPL shares cost, convert to EUR?
GET /api/multi/weather-time?q=Weather in Tokyo and what time is it there?
```

---

## Logging & Observability

Two logging mechanisms are wired automatically — no changes needed in controllers.

### 1. `LoggingToolCallingManager` — per-tool logging

> File: `advisor/LoggingToolCallingManager.java`, registered as `@Bean @Primary` in `AiConfig`

Wraps the default `ToolCallingManager`. Every tool execution logs:

```
┌──────────────────────────────────────────────────────
│  TOOL EXECUTION  (1 tool call(s) requested)
│  >>>  Tool  : getCurrentWeather
│  >>>  Input : {"city":"London","unit":null}
│------------------------------------------------------
│  <<<  Tool   : getCurrentWeather
│  <<<  Result : {"city":"London","temperature":15.0,...}
│  Execution time: 3ms
└──────────────────────────────────────────────────────
```

All tool log lines are tagged with the `TOOL` SLF4J marker, routing them to the dedicated tools log file.

### 2. `SimpleLoggerAdvisor` — request/response logging

Wired as `defaultAdvisors` on both ChatClient beans. Logs the full prompt (including tool schemas) and the final response at DEBUG level.

### Log files

Configured in `src/main/resources/logback-spring.xml` using Logback with rolling file policy:

```
logs/
├── spring-ai-tool-calling.log        # all INFO+ logs, rolls daily / 10MB, keeps 7 days
└── spring-ai-tool-calling-tools.log  # TOOL-marker lines only (before/after every tool call)
```

**Rolling policy:** daily rotation + size cap (`10MB` per file, `200MB` total, `7 days` history).

### How the layers fit together

```
ChatClient.prompt("What time is it in Tokyo?").tools(new DateTimeTools()).call()
    │
    ├─ SimpleLoggerAdvisor          → logs: full request with tool definitions
    │
    ├─ ToolCallAdvisor loop
    │       │
    │       ├─ ChatModel.call()     → model responds: call getDateTimeInTimezone('Asia/Tokyo')
    │       │
    │       └─ LoggingToolCallingManager.executeToolCalls()
    │               >>> Tool  : getDateTimeInTimezone
    │               >>> Input : {"timezone":"Asia/Tokyo"}
    │               <<< Tool  : getDateTimeInTimezone
    │               <<< Result: 2024-01-15 19:30:00 JST
    │
    └─ SimpleLoggerAdvisor          → logs: final response text
```

---

## Key API Reference

```java
// Register @Tool-annotated class
ChatClient.prompt(q).tools(new MyTools()).call().content();

// Register multiple classes
ChatClient.prompt(q).tools(new ToolsA(), new ToolsB()).call().content();

// Register explicit ToolCallback[]
ChatClient.prompt(q).toolCallbacks(ToolCallbacks.from(new MyTools())).call().content();

// Default tools (always available)
ChatClient.builder(model).defaultTools(new MyTools()).build();

// Inject ToolContext
ChatClient.prompt(q).tools(new MyTools())
    .toolContext(Map.of("tenantId", "acme", "userRole", "admin"))
    .call().content();

// FunctionToolCallback
FunctionToolCallback.builder("name", fn)
    .description("...")
    .inputType(InputRecord.class)
    .build();

// User-controlled loop
ToolCallingChatOptions options = ToolCallingChatOptions.builder()
    .toolCallbacks(tools)
    .internalToolExecutionEnabled(false)
    .build();
```

---

## Important Package Names (Spring AI 2.0.0-M2)

> These differ from what the official docs show — the correct packages are listed here.

| Class | Package |
|---|---|
| `@Tool`, `@ToolParam` | `org.springframework.ai.tool.annotation` |
| `ToolContext` | `org.springframework.ai.chat.model` |
| `ToolCallbacks` (static util) | `org.springframework.ai.support` |
| `FunctionToolCallback` | `org.springframework.ai.tool.function` |
| `ToolCallingManager` | `org.springframework.ai.model.tool` |
| `ToolCallingChatOptions` | `org.springframework.ai.model.tool` |
| `ToolExecutionResult` | `org.springframework.ai.model.tool` |
| `ToolExecutionExceptionProcessor` | `org.springframework.ai.tool.execution` |
| `SimpleLoggerAdvisor` | `org.springframework.ai.chat.client.advisor` |

---

## References

- [Spring AI Tool Calling Docs](https://docs.spring.io/spring-ai/reference/api/tools.html)
- [Spring AI Reference](https://docs.spring.io/spring-ai/reference/)
- [Ollama Models with Tool Support](https://ollama.com/search?q=&c=tools)
