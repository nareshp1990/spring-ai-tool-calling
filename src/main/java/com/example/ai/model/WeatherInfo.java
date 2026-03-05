package com.example.ai.model;

/**
 * Represents weather data returned by weather tools.
 * Spring AI auto-serializes this record to JSON when the tool returns it.
 */
public record WeatherInfo(
        String city,
        double temperature,
        String unit,         // "celsius" or "fahrenheit"
        String condition,    // e.g. "Sunny", "Cloudy", "Rainy"
        int humidity,
        double windSpeed
) {}
