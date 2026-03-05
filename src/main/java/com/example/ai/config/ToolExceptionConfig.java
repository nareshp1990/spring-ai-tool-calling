package com.example.ai.config;

import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * CONCEPT 5 (continued): Custom ToolExecutionExceptionProcessor
 * ==============================================================
 * Override the default exception handling for ALL tool calls.
 *
 * Default behavior:
 * - RuntimeException → message returned to model as error string
 * - The model then explains the error to the user
 *
 * This custom processor:
 * - Always sends a structured error message back to the model
 * - Includes the exception type for better model responses
 * - Logs the error for debugging
 *
 * UNCOMMENT the @Bean below to activate custom error handling.
 * Comment out to use Spring AI's DefaultToolExecutionExceptionProcessor.
 *
 * Property alternative (no code needed):
 *   spring.ai.tools.throw-exception-on-error=true  → always throw to caller
 *   spring.ai.tools.throw-exception-on-error=false → always send to model (default)
 */
@Configuration
public class ToolExceptionConfig {

    /**
     * Custom processor: format errors nicely for the model to understand.
     *
     * Uncomment to enable custom error handling globally.
     */
    // @Bean
    public ToolExecutionExceptionProcessor customToolExceptionProcessor() {
        return exception -> {
            Throwable cause = exception.getCause();
            String errorType = cause != null ? cause.getClass().getSimpleName() : "UnknownError";
            String message = cause != null ? cause.getMessage() : exception.getMessage();

            System.err.println("[TOOL ERROR] " + errorType + ": " + message);

            // This string is sent back to the AI model
            // The model will use this to formulate a user-friendly response
            return String.format("[Tool Error - %s]: %s. Please adjust your request and try again.",
                    errorType, message);
        };
    }
}
