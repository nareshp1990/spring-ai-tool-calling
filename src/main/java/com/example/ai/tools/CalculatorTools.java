package com.example.ai.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

/**
 * CONCEPT 5: Error Handling in Tools
 * =====================================
 * What happens when a tool throws an exception?
 *
 * Default behavior (spring.ai.tools.throw-exception-on-error=false):
 * - RuntimeException → message sent back to the model as an error string
 *   The model can then respond intelligently ("I can't divide by zero")
 * - Checked exceptions/Errors → propagated to the caller (crashes the request)
 *
 * Custom behavior via ToolExecutionExceptionProcessor bean:
 * - Override how ALL tool exceptions are handled
 * - See ErrorHandlingConfig.java for the custom processor example
 *
 * Property to always throw: spring.ai.tools.throw-exception-on-error=true
 *
 * This class also demonstrates:
 * - Multiple @Tool methods in a single class (all get registered together)
 * - Primitive parameter types (double, int)
 */
public class CalculatorTools {

    // -----------------------------------------------------------------------
    // Example 5a: Basic arithmetic - happy path tools
    // -----------------------------------------------------------------------
    // NOTE ON PARAMETER NAMING:
    // Parameter names become JSON schema field names. Descriptive names (firstNumber,
    // secondNumber) are far less likely to be confused by the model than a, b, x, y.
    // The model uses these field names to fill in values from the user's question.

    @Tool(description = "Add exactly two individual numbers and return their sum. Use this for 'X plus Y' or 'X + Y'.")
    public double add(
            @ToolParam(description = "The first number to add") double firstNumber,
            @ToolParam(description = "The second number to add") double secondNumber) {
        return firstNumber + secondNumber;
    }

    @Tool(description = "Subtract the second number from the first. Use this for 'X minus Y' or 'X - Y'.")
    public double subtract(
            @ToolParam(description = "The number to subtract from (minuend)") double firstNumber,
            @ToolParam(description = "The number to subtract (subtrahend)") double secondNumber) {
        return firstNumber - secondNumber;
    }

    @Tool(description = "Multiply exactly two individual numbers together. Use this for 'X times Y' or 'X * Y'.")
    public double multiply(
            @ToolParam(description = "The first number to multiply") double firstNumber,
            @ToolParam(description = "The second number to multiply") double secondNumber) {
        return firstNumber * secondNumber;
    }

    // -----------------------------------------------------------------------
    // Example 5b: Tool that throws RuntimeException
    // By default, this error message is sent BACK to the model.
    // The model then says "I cannot divide by zero" instead of crashing.
    // -----------------------------------------------------------------------
    @Tool(description = "Divide the first number by the second. Use this for 'X divided by Y'. Will report an error if divisor is zero.")
    public double divide(
            @ToolParam(description = "The dividend (number to be divided)") double firstNumber,
            @ToolParam(description = "The divisor (number to divide by) - cannot be zero") double secondNumber) {

        if (secondNumber == 0) {
            // RuntimeException → Spring AI sends this message back to the model
            // The model will respond: "I cannot perform this division because..."
            throw new IllegalArgumentException("Cannot divide by zero. Please provide a non-zero divisor.");
        }
        return firstNumber / secondNumber;
    }

    // -----------------------------------------------------------------------
    // Example 5c: Tool with compound calculation + error handling
    // Shows that tools can call each other and still handle errors properly
    // -----------------------------------------------------------------------
    @Tool(description = "Calculate the average of a list of numbers.")
    public double average(
            @ToolParam(description = "Comma-separated list of numbers, e.g. '10,20,30,40'") String numbers) {

        if (numbers == null || numbers.isBlank()) {
            throw new IllegalArgumentException("Please provide at least one number.");
        }

        String[] parts = numbers.split(",");
        double sum = 0;
        for (String part : parts) {
            try {
                sum += Double.parseDouble(part.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid number in list: '" + part.trim() + "'");
            }
        }
        return sum / parts.length;
    }

    // -----------------------------------------------------------------------
    // Example 5d: Power/exponent - shows integer parameter type
    // -----------------------------------------------------------------------
    @Tool(description = "Raise a base number to an exponent. Use this for 'X to the power of Y' or 'X^Y'.")
    public double power(
            @ToolParam(description = "The base number to raise") double base,
            @ToolParam(description = "The exponent (integer power to raise base to)") int exponent) {
        return Math.pow(base, exponent);
    }
}
