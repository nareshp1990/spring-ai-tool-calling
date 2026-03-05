package com.example.ai.tools;

import com.example.ai.model.WeatherInfo;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * CONCEPT 2: @ToolParam - Controlling Parameter Behavior
 * =======================================================
 * @ToolParam lets you:
 * 1. Add descriptions so the model knows how to fill each parameter
 * 2. Mark parameters as optional (required = false)
 *    - If required=false and not provided, the parameter will be null
 *    - Always mark truly optional params to prevent the model from hallucinating values!
 *
 * The AI generates a JSON Schema from your method signature.
 * @ToolParam descriptions become part of that schema.
 */
public class WeatherTools {

    // Mock weather data - in real life this would call a weather API
    private static final Map<String, WeatherInfo> WEATHER_DB = Map.of(
            "london",   new WeatherInfo("London",   15.0, "celsius", "Cloudy",  75, 20.0),
            "new york", new WeatherInfo("New York", 22.0, "celsius", "Sunny",   60, 15.0),
            "tokyo",    new WeatherInfo("Tokyo",    28.0, "celsius", "Humid",   80, 10.0),
            "paris",    new WeatherInfo("Paris",    18.0, "celsius", "Partly Cloudy", 65, 12.0),
            "sydney",   new WeatherInfo("Sydney",   25.0, "celsius", "Sunny",   55, 18.0)
    );

    // -----------------------------------------------------------------------
    // Example 2a: Required + Optional parameters
    // unit is optional - if not specified, default to Celsius
    // Without required=false, the model might try to guess or ask for the unit
    // -----------------------------------------------------------------------
    @Tool(description = "Get the current weather for a city. Returns temperature, humidity, wind speed, and conditions.")
    public WeatherInfo getCurrentWeather(
            @ToolParam(description = "Name of the city, e.g. 'London', 'New York', 'Tokyo'")
            String city,

            @ToolParam(required = false, description = "Temperature unit: 'celsius' or 'fahrenheit'. Defaults to celsius if not specified.")
            String unit) {

        WeatherInfo base = WEATHER_DB.getOrDefault(city.toLowerCase(),
                new WeatherInfo(city, 20.0, "celsius", "Unknown", 60, 10.0));

        // If user wants fahrenheit, convert
        if ("fahrenheit".equalsIgnoreCase(unit)) {
            double tempF = (base.temperature() * 9.0 / 5.0) + 32;
            return new WeatherInfo(base.city(), tempF, "fahrenheit", base.condition(), base.humidity(), base.windSpeed());
        }
        return base;
    }

    // -----------------------------------------------------------------------
    // Example 2b: Multiple parameters with clear descriptions
    // days is required - AI must extract from user's question
    // -----------------------------------------------------------------------
    @Tool(description = "Get a weather forecast for a city for the next N days.")
    public List<String> getWeatherForecast(
            @ToolParam(description = "City name for the forecast")
            String city,

            @ToolParam(description = "Number of days to forecast, between 1 and 7")
            int days) {

        String[] conditions = {"Sunny", "Cloudy", "Rainy", "Partly Cloudy", "Thunderstorm", "Windy", "Clear"};
        Random random = new Random(city.hashCode());

        List<String> forecast = new java.util.ArrayList<>();
        for (int i = 1; i <= Math.min(days, 7); i++) {
            String condition = conditions[random.nextInt(conditions.length)];
            double temp = 15 + random.nextDouble() * 15;
            forecast.add(String.format("Day %d: %s, %.1f°C", i, condition, temp));
        }
        return forecast;
    }

    // -----------------------------------------------------------------------
    // Example 2c: Tool with enum-like parameter guidance in description
    // -----------------------------------------------------------------------
    @Tool(description = "Compare weather between two cities side by side.")
    public String compareWeather(
            @ToolParam(description = "First city name to compare") String city1,
            @ToolParam(description = "Second city name to compare") String city2) {

        WeatherInfo w1 = getCurrentWeather(city1, null);
        WeatherInfo w2 = getCurrentWeather(city2, null);

        return String.format(
                "%s: %.1f°C, %s | %s: %.1f°C, %s",
                w1.city(), w1.temperature(), w1.condition(),
                w2.city(), w2.temperature(), w2.condition()
        );
    }
}
