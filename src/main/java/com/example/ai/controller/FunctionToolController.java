package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.function.WeatherFunction;
import com.example.ai.model.WeatherRequest;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONCEPTS 7 & 8: FunctionToolCallback and @Bean-registered tools
 * =================================================================
 *
 * CONCEPT 7 - FunctionToolCallback (inline Function<>):
 *   GET /api/function/weather?q=What's the weather in Bangalore?
 *   GET /api/function/weather?q=Weather in Mumbai in fahrenheit
 *
 * CONCEPT 8 - @Bean registered ToolCallback (injected by Spring):
 *   GET /api/function/currency?q=Convert 100 USD to EUR
 *   GET /api/function/currency?q=How much is 1000 INR in USD?
 *
 *   GET /api/function/coordinates?q=What's the weather at latitude 40.7, longitude -74.0?
 *   GET /api/function/coordinates?q=Weather at lat 51.5 lon -0.12 (London coordinates)
 *
 * CONCEPT 7+8 combined:
 *   GET /api/function/all?q=What's the weather in Tokyo and convert 200 USD to EUR?
 */
@RestController
@RequestMapping("/api/function")
public class FunctionToolController {

    private final ChatClientProvider provider;
    private final ToolCallback currencyConverter;     // injected @Bean
    private final ToolCallback weatherByCoordinates;  // injected @Bean

    public FunctionToolController(
            ChatClientProvider provider,
            @Qualifier("currencyConverter") ToolCallback currencyConverter,
            @Qualifier("weatherByCoordinates") ToolCallback weatherByCoordinates) {
        this.provider = provider;
        this.currencyConverter = currencyConverter;
        this.weatherByCoordinates = weatherByCoordinates;
    }

    /**
     * CONCEPT 7: FunctionToolCallback - wraps a Function<> into a ToolCallback.
     * The FunctionToolCallback.builder() creates a tool with:
     * - A name ("weatherLookup")
     * - A description (tells model when to use it)
     * - An inputType (Spring AI generates JSON schema from WeatherRequest record)
     * - The function to execute
     */
    @GetMapping("/weather")
    public String weatherViaFunction(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        // Build the ToolCallback from our Function<WeatherRequest, WeatherInfo>
        ToolCallback weatherTool = FunctionToolCallback
                .builder("weatherLookup", new WeatherFunction())
                .description("Get current weather for a city. Optionally specify temperature unit (celsius/fahrenheit).")
                .inputType(WeatherRequest.class)  // Spring AI generates JSON schema from this record
                .build();

        return this.provider.getClient(provider)
                .prompt(q)
                .toolCallbacks(weatherTool)  // single ToolCallback
                .call()
                .content();
    }

    /**
     * CONCEPT 8: Using a Spring @Bean ToolCallback.
     * The currencyConverter bean is defined in FunctionBeansConfig.
     * Injected by Spring - can leverage full DI (repositories, services, etc.)
     */
    @GetMapping("/currency")
    public String currencyConversion(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .toolCallbacks(currencyConverter)  // Spring-managed bean
                .call()
                .content();
    }

    /**
     * Another @Bean ToolCallback example - geographic coordinates weather.
     */
    @GetMapping("/coordinates")
    public String weatherByCoordinates(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .toolCallbacks(weatherByCoordinates)
                .call()
                .content();
    }

    /**
     * Combine FunctionToolCallback (inline) + @Bean tools in one call.
     * The model will use whichever tool(s) it needs to answer the question.
     */
    @GetMapping("/all")
    public String allFunctionTools(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        // Build inline FunctionToolCallback
        ToolCallback weatherTool = FunctionToolCallback
                .builder("weatherLookup", new WeatherFunction())
                .description("Get current weather for a city")
                .inputType(WeatherRequest.class)
                .build();

        return this.provider.getClient(provider)
                .prompt(q)
                .toolCallbacks(weatherTool, currencyConverter, weatherByCoordinates) // mix of inline + beans
                .call()
                .content();
    }
}
