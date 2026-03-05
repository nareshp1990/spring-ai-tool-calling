package com.example.ai.config;

import com.example.ai.model.WeatherInfo;
import com.example.ai.model.WeatherRequest;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.function.Function;

/**
 * CONCEPT 8: Registering Functions as Tools via Spring @Bean
 * ===========================================================
 * Instead of passing tool instances at call-time (.tools(new WeatherTools())),
 * you can register tools as Spring beans and reference them by name.
 *
 * Two approaches shown here:
 *
 * Approach A: @Bean returning Function<> + FunctionToolCallback
 *   - Full control over the ToolCallback configuration
 *   - Inject the ToolCallback bean by name in your controller
 *
 * Approach B: @Bean returning Function<> (raw)
 *   - Spring AI auto-detects Function beans and registers them as tools
 *   - Reference by bean name with .toolNames("beanName")
 *   - Requires description to be set elsewhere (via @Description or builder)
 *
 * Bean-based tools can leverage Spring DI (inject repositories, services, etc.)
 * which is the main advantage over anonymous lambda tools.
 */
@Configuration
public class FunctionBeansConfig {

    /**
     * Approach A: Fully configured ToolCallback bean.
     * Use: inject this bean and pass to .toolCallbacks(currencyConverter)
     */
    @Bean
    public ToolCallback currencyConverter() {
        return FunctionToolCallback
                .builder("currencyConverter", (CurrencyRequest req) -> {
                    // Simplified mock exchange rates
                    double rate = switch (req.from().toUpperCase() + "_" + req.to().toUpperCase()) {
                        case "USD_EUR" -> 0.92;
                        case "EUR_USD" -> 1.09;
                        case "USD_INR" -> 83.12;
                        case "INR_USD" -> 0.012;
                        case "USD_GBP" -> 0.79;
                        case "GBP_USD" -> 1.27;
                        default -> 1.0;
                    };
                    double converted = req.amount() * rate;
                    return String.format("%.2f %s = %.2f %s (rate: %.4f)",
                            req.amount(), req.from(), converted, req.to(), rate);
                })
                .description("Convert currency from one type to another. E.g. USD to EUR, INR to USD.")
                .inputType(CurrencyRequest.class)
                .build();
    }

    /**
     * Approach B: Raw Function bean - Spring AI auto-discovers it.
     * Reference by name in .toolNames("weatherByCoordinates")
     *
     * NOTE: For Spring AI to discover this as a tool, you also need to
     * configure the description - typically via a ToolCallback wrapper (as in Approach A)
     * or by using the FunctionToolCallback.builder() approach.
     */
    @Bean
    public ToolCallback weatherByCoordinates() {
        return FunctionToolCallback
                .builder("weatherByCoordinates", (CoordinateRequest req) -> {
                    // Mock: real implementation would call a geo/weather API
                    String hemisphere = req.lat() > 0 ? "Northern" : "Southern";
                    String climate = Math.abs(req.lat()) < 23 ? "Tropical" :
                            Math.abs(req.lat()) < 45 ? "Temperate" : "Polar";
                    double temp = 30 - Math.abs(req.lat()) * 0.5;
                    return String.format("Coordinates (%.2f, %.2f): ~%.1f°C, %s %s climate",
                            req.lat(), req.lon(), temp, hemisphere, climate);
                })
                .description("Get weather information for geographic coordinates (latitude, longitude).")
                .inputType(CoordinateRequest.class)
                .build();
    }

    // Input/output records for the bean functions
    public record CurrencyRequest(double amount, String from, String to) {}
    public record CoordinateRequest(double lat, double lon) {}
}
