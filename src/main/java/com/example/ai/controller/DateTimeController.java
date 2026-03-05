package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.tools.DateTimeTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONCEPT 1: Basic @Tool annotation - REST API demo
 * ==================================================
 * Shows three ways to wire @Tool methods to a ChatClient call.
 *
 * Test endpoints:
 *
 * 1. Ask "what time is it":
 *    GET /api/datetime/ask?q=What time is it now?&provider=openai
 *    GET /api/datetime/ask?q=What time is it now?&provider=ollama
 *
 * 2. Timezone conversion:
 *    GET /api/datetime/ask?q=What time is it in Tokyo and New York right now?
 *
 * 3. Day info:
 *    GET /api/datetime/ask?q=What day of the week was Christmas 2023?
 *
 * 4. Timezone convert:
 *    GET /api/datetime/ask?q=Convert 2024-01-15 09:00:00 from UTC to America/New_York
 *
 * Flow: User question → Model identifies needed tool → Spring AI calls the @Tool method
 *       → Result returned to model → Model formulates final response
 */
@RestController
@RequestMapping("/api/datetime")
public class DateTimeController {

    private final ChatClientProvider provider;

    public DateTimeController(ChatClientProvider provider) {
        this.provider = provider;
    }

    /**
     * Core endpoint: pass any date/time question and watch the model call the right tool.
     *
     * @param q        Your question in natural language
     * @param provider "openai" (default) or "ollama"
     */
    @GetMapping("/ask")
    public String ask(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        ChatClient chatClient = this.provider.getClient(provider);

        // KEY: .tools(new DateTimeTools()) registers ALL @Tool methods in DateTimeTools
        // The model automatically chooses which tool to call based on the question
        return chatClient
                .prompt(q)
                .tools(new DateTimeTools())    // registers 4 tools at once
                .call()
                .content();
    }

    /**
     * Shows how to use default tools (registered once for all requests via builder).
     * Use this when the same tools are needed for every chat interaction.
     *
     * GET /api/datetime/default?q=What day is today?
     */
    @GetMapping("/default")
    public String withDefaultTools(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        // Build a ChatClient WITH default tools - these tools are always available
        // regardless of what's passed at call time
        return ChatClient.builder(this.provider.getModel(provider))
                .defaultTools(new DateTimeTools())  // tools always registered
                .build()
                .prompt(q)
                .call()
                .content();
    }
}
