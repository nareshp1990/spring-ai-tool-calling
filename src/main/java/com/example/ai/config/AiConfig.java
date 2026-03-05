package com.example.ai.config;

import com.example.ai.advisor.LoggingToolCallingManager;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Creates named ChatClient beans for OpenAI and Ollama.
 * Inject these by name using @Qualifier("openAiChatClient") or @Qualifier("ollamaChatClient").
 *
 * All REST endpoints accept ?provider=openai (default) or ?provider=ollama.
 *
 * Two advisors are wired as defaults on every ChatClient:
 *
 *   1. SimpleLoggerAdvisor  – logs the full ChatClientRequest (user prompt + tool definitions)
 *                             and the final ChatClientResponse at DEBUG level.
 *                             Activate by setting: logging.level.org.springframework.ai=DEBUG
 *
 *   2. LoggingToolCallingManager (@Bean) – intercepts every tool execution, printing:
 *                             >>> Tool name + JSON input arguments
 *                             <<< Tool name + result string
 *                             + execution time in ms
 *
 * Log output example:
 *   ┌──────────────────────────────────────────────────────
 *   │  TOOL EXECUTION  (1 tool call(s) requested)
 *   │  >>>  Tool  : getCurrentDateTime
 *   │  >>>  Input : {}
 *   │------------------------------------------------------
 *   │  <<<  Tool   : getCurrentDateTime
 *   │  <<<  Result : 2024-01-15 10:30:00
 *   │  Execution time: 2ms
 *   └──────────────────────────────────────────────────────
 */
@Configuration
public class AiConfig {

    /**
     * LOGGING BEAN 1:
     * Override the default ToolCallingManager with our logging decorator.
     * This is picked up automatically by the ToolCallAdvisor in the chain.
     * Every tool execution across ALL controllers logs before/after automatically.
     */
    @Bean
    @Primary
    public ToolCallingManager toolCallingManager() {
        return new LoggingToolCallingManager(ToolCallingManager.builder().build());
    }

    /**
     * OpenAI ChatClient with SimpleLoggerAdvisor wired in.
     * SimpleLoggerAdvisor logs the full request + response at DEBUG.
     * Requires OPENAI_API_KEY env variable.
     */
    @Bean
    @Primary
    @Qualifier("openAiChatClient")
    public ChatClient openAiChatClient(OpenAiChatModel chatModel) {
        return ChatClient.builder(chatModel)
                // LOGGING BEAN 2: logs full request (prompt + tool schema) + final response
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }

    /**
     * Ollama ChatClient with SimpleLoggerAdvisor wired in.
     * Requires Ollama running at http://localhost:11434
     * Setup: brew install ollama && ollama pull mistral
     */
    @Bean
    @Qualifier("ollamaChatClient")
    public ChatClient ollamaChatClient(OllamaChatModel chatModel) {
        return ChatClient.builder(chatModel)
                .defaultAdvisors(new SimpleLoggerAdvisor())
                .build();
    }
}
