package com.example.ai.model;

/**
 * Input record for the FunctionToolCallback weather example.
 * The AI model populates these fields based on the user's question.
 */
public record WeatherRequest(
        String city,
        String unit  // "celsius" or "fahrenheit"
) {}
