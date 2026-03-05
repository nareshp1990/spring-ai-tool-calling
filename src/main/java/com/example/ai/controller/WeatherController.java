package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.tools.WeatherTools;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONCEPT 2: @ToolParam - Parameter descriptions and optional params
 * ==================================================================
 *
 * Test endpoints:
 *
 * Required param only:
 *   GET /api/weather/ask?q=What's the weather in London?
 *
 * Optional param provided:
 *   GET /api/weather/ask?q=What's the weather in Tokyo in fahrenheit?
 *
 * Optional param not provided (model won't hallucinate it):
 *   GET /api/weather/ask?q=Tell me the weather in Paris (unit not mentioned)
 *
 * Multi-day forecast:
 *   GET /api/weather/ask?q=Give me a 5-day forecast for New York
 *
 * Compare cities:
 *   GET /api/weather/ask?q=Compare the weather between London and Tokyo
 *
 * Test with Ollama:
 *   GET /api/weather/ask?q=What's the weather in Sydney?&provider=ollama
 */
@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final ChatClientProvider provider;

    public WeatherController(ChatClientProvider provider) {
        this.provider = provider;
    }

    /**
     * Demonstrates @ToolParam with required and optional parameters.
     * Notice: if you ask "weather in London" without a unit, the model
     * will NOT hallucinate a unit value because it's marked required=false.
     */
    @GetMapping("/ask")
    public String ask(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new WeatherTools())
                .call()
                .content();
    }

    /**
     * Alternative: Use ToolCallbacks.from() to create tool callbacks explicitly.
     * This gives you more control over which tools are registered.
     *
     * GET /api/weather/callbacks?q=What's the weather in Tokyo?
     */
    @GetMapping("/callbacks")
    public String withToolCallbacks(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        // ToolCallbacks.from() scans the object for @Tool annotations
        // and creates ToolCallback instances for each one
        var callbacks = ToolCallbacks.from(new WeatherTools());

        return this.provider.getClient(provider)
                .prompt(q)
                .toolCallbacks(callbacks)  // explicit ToolCallback[] registration
                .call()
                .content();
    }
}
