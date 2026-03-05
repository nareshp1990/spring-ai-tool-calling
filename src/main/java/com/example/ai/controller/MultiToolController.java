package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.function.WeatherFunction;
import com.example.ai.model.WeatherRequest;
import com.example.ai.tools.*;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONCEPT 10: Combining Multiple Tools - The Real Power of Tool Calling
 * =======================================================================
 * When you provide multiple tool classes, the model can:
 * - Call multiple tools in a single conversation turn
 * - Chain tools (use output of one as input to another)
 * - Pick the right tool from a large set based on context
 *
 * This endpoint gives the model access to ALL our tools at once.
 * Test with complex multi-domain questions:
 *
 *   GET /api/multi/ask?q=What time is it in Tokyo, and what's the weather there?
 *   GET /api/multi/ask?q=Compare AAPL and MSFT stocks, and calculate the price difference
 *   GET /api/multi/ask?q=What's 15% of the current TSLA stock price?
 *   GET /api/multi/ask?q=What time is it, list our customers, and what's the weather in London?&tenant=acme
 *
 * Chat assistant with persistent tools:
 *   GET /api/multi/assistant?q=I need a financial briefing: AAPL stock, current time, and weather in NY
 */
@RestController
@RequestMapping("/api/multi")
public class MultiToolController {

    private final ChatClientProvider provider;
    private final ToolCallback currencyConverter;

    public MultiToolController(
            ChatClientProvider provider,
            @Qualifier("currencyConverter") ToolCallback currencyConverter) {
        this.provider = provider;
        this.currencyConverter = currencyConverter;
    }

    /**
     * All tools combined - the model picks whichever it needs.
     * Great for complex multi-domain questions.
     */
    @GetMapping("/ask")
    public String allTools(
            @RequestParam String q,
            @RequestParam(defaultValue = "acme") String tenant,
            @RequestParam(defaultValue = "openai") String provider) {

        ToolCallback weatherFunction = FunctionToolCallback
                .builder("weatherFunction", new WeatherFunction())
                .description("Get weather for a city using a function-based tool")
                .inputType(WeatherRequest.class)
                .build();

        return this.provider.getClient(provider)
                .prompt(q)
                // Mix @Tool-annotated classes AND FunctionToolCallback AND @Bean tools
                .tools(
                        new DateTimeTools(),    // @Tool: time/date operations
                        new WeatherTools(),     // @Tool: weather with @ToolParam
                        new CalculatorTools(),  // @Tool: math + error handling
                        new StockTools()        // @Tool: multiple tools in one class
                )
                .toolCallbacks(
                        weatherFunction,        // FunctionToolCallback
                        currencyConverter       // @Bean ToolCallback
                )
                .toolContext(java.util.Map.of("tenantId", tenant, "userRole", "admin"))
                .call()
                .content();
    }

    /**
     * Financial assistant - demonstrates tool chaining.
     * The model might: get stock price → calculate percentage → check time
     *
     * GET /api/multi/finance?q=What is 10% of the current price of MSFT stock?
     * GET /api/multi/finance?q=How much would 50 AAPL shares cost, and convert that to EUR?
     */
    @GetMapping("/finance")
    public String financialAssistant(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new StockTools(), new CalculatorTools())
                .toolCallbacks(currencyConverter)
                .call()
                .content();
    }

    /**
     * Shows that tools can be mixed from @Tool classes and FunctionToolCallback
     * in a single ChatClient call.
     *
     * GET /api/multi/weather-time?q=What's the weather in Tokyo and what time is it there?
     */
    @GetMapping("/weather-time")
    public String weatherAndTime(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new DateTimeTools())    // @Tool class
                .tools(new WeatherTools())     // another @Tool class (chained .tools() calls)
                .call()
                .content();
    }
}
