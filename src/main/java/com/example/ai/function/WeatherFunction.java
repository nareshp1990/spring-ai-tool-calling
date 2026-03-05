package com.example.ai.function;

import com.example.ai.model.WeatherInfo;
import com.example.ai.model.WeatherRequest;

import java.util.Map;
import java.util.function.Function;

/**
 * CONCEPT 7: FunctionToolCallback - Using Java Function<> as a Tool
 * ==================================================================
 * Alternative to @Tool annotation: implement Function<Request, Response>
 * and wrap it with FunctionToolCallback.builder().
 *
 * Advantages over @Tool:
 * - Type-safe: input/output types are strongly typed records
 * - Testable: pure function, easy to unit test
 * - Spring-friendly: can be a @Bean (injected, managed lifecycle)
 * - Works well with existing service classes
 *
 * How it works:
 * - Spring AI generates a JSON schema from the INPUT record type
 * - The model fills in the record fields from the user's request
 * - Your function receives the populated record and returns a response
 *
 * Registration (in FunctionToolController):
 *   FunctionToolCallback.builder("weatherLookup", new WeatherFunction())
 *       .description("Get current weather for a city")
 *       .inputType(WeatherRequest.class)
 *       .build()
 */
public class WeatherFunction implements Function<WeatherRequest, WeatherInfo> {

    private static final Map<String, WeatherInfo> WEATHER_DB = Map.of(
            "london",    new WeatherInfo("London",    15.0, "celsius", "Cloudy",       75, 20.0),
            "new york",  new WeatherInfo("New York",  22.0, "celsius", "Sunny",        60, 15.0),
            "tokyo",     new WeatherInfo("Tokyo",     28.0, "celsius", "Humid",        80, 10.0),
            "bangalore", new WeatherInfo("Bangalore", 26.0, "celsius", "Partly Cloudy", 70, 8.0),
            "mumbai",    new WeatherInfo("Mumbai",    32.0, "celsius", "Hot & Humid",  85, 12.0)
    );

    @Override
    public WeatherInfo apply(WeatherRequest request) {
        WeatherInfo base = WEATHER_DB.getOrDefault(
                request.city().toLowerCase(),
                new WeatherInfo(request.city(), 20.0, "celsius", "Unknown", 60, 10.0)
        );

        if ("fahrenheit".equalsIgnoreCase(request.unit())) {
            double tempF = (base.temperature() * 9.0 / 5.0) + 32;
            return new WeatherInfo(base.city(), tempF, "fahrenheit",
                    base.condition(), base.humidity(), base.windSpeed());
        }
        return base;
    }
}
