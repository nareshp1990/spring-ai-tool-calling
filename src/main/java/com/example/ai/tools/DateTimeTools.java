package com.example.ai.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * CONCEPT 1: Basic @Tool Annotation
 * ===================================
 * The @Tool annotation transforms a regular Java method into an AI-callable tool.
 *
 * Key points:
 * - description: tells the AI WHEN and HOW to use this tool (very important!)
 * - The method name becomes the tool name by default (can override with name="...")
 * - Return type can be String, POJO, record, primitive - Spring AI serializes it to JSON
 * - Parameters are extracted from the user's natural language by the AI model
 *
 * The AI model never calls tools directly - Spring AI intercepts the model's
 * tool-call request, executes your Java method, and sends the result back.
 */
public class DateTimeTools {

    // -----------------------------------------------------------------------
    // Example 1a: Tool with NO parameters
    // The simplest tool - no inputs, just returns current state
    // -----------------------------------------------------------------------
    @Tool(description = "Get the current date and time. Use this when the user asks what time or date it is.")
    public String getCurrentDateTime() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    // -----------------------------------------------------------------------
    // Example 1b: Tool with ONE parameter + @ToolParam description
    // @ToolParam gives the model more context about how to fill this parameter
    // -----------------------------------------------------------------------
    @Tool(description = "Get the current date and time in a specific timezone.")
    public String getDateTimeInTimezone(
            @ToolParam(description = "IANA timezone name, e.g. 'America/New_York', 'Europe/London', 'Asia/Kolkata'")
            String timezone) {
        ZonedDateTime zdt = ZonedDateTime.now(ZoneId.of(timezone));
        return zdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));
    }

    // -----------------------------------------------------------------------
    // Example 1c: Tool with MULTIPLE parameters
    // Shows how AI extracts multiple values from one natural language question
    // -----------------------------------------------------------------------
    @Tool(description = "Convert a date/time from one timezone to another.")
    public String convertTimezone(
            @ToolParam(description = "Date and time to convert in format: yyyy-MM-dd HH:mm:ss") String dateTime,
            @ToolParam(description = "Source IANA timezone, e.g. 'UTC', 'America/Los_Angeles'") String fromTimezone,
            @ToolParam(description = "Target IANA timezone to convert to") String toTimezone) {

        LocalDateTime ldt = LocalDateTime.parse(dateTime, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        ZonedDateTime sourceZdt = ldt.atZone(ZoneId.of(fromTimezone));
        ZonedDateTime targetZdt = sourceZdt.withZoneSameInstant(ZoneId.of(toTimezone));
        return targetZdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));
    }

    // -----------------------------------------------------------------------
    // Example 1d: Tool that returns a rich structured message (not just String)
    // Spring AI serializes the return value to JSON for the model to read
    // -----------------------------------------------------------------------
    @Tool(description = "Get detailed information about a specific day of the week for a given date.")
    public String getDayInfo(
            @ToolParam(description = "Date in ISO format yyyy-MM-dd") String date) {

        var parsedDate = java.time.LocalDate.parse(date);
        return String.format(
                "Date: %s, Day: %s, Week of year: %d, Day of year: %d, Is weekend: %s",
                parsedDate,
                parsedDate.getDayOfWeek(),
                parsedDate.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear()),
                parsedDate.getDayOfYear(),
                (parsedDate.getDayOfWeek().getValue() >= 6) ? "Yes" : "No"
        );
    }
}
