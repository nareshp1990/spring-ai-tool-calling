package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.tools.CalculatorTools;
import com.example.ai.tools.DateTimeTools;
import com.example.ai.tools.StockTools;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONCEPT 9: User-Controlled Tool Execution (Manual Loop)
 * =========================================================
 * By default, Spring AI handles the tool-calling loop automatically:
 *   Model calls tool → Spring AI executes → result sent back → model replies
 *
 * With internalToolExecutionEnabled(false), YOU control the loop:
 *   - You can intercept every tool call
 *   - Add logging, authorization checks, rate limiting
 *   - Modify tool results before sending back to model
 *   - Implement custom retry logic
 *   - Stop the loop based on custom conditions
 *
 * Test endpoints:
 *   GET /api/manual/auto?q=What is 15 + 27?
 *   (Framework-controlled - standard behavior)
 *
 *   GET /api/manual/controlled?q=What is 15 + 27?
 *   (User-controlled - you manage the loop, with debug logging)
 *
 *   GET /api/manual/controlled?q=What's the stock price of AAPL and the current time?
 *   (Watch the log: model calls 2 tools in separate iterations)
 *
 * Observe the difference in server logs between the two endpoints!
 */
@RestController
@RequestMapping("/api/manual")
public class ManualToolController {

    private final ChatClientProvider provider;

    // Injected from AiConfig — this is the LoggingToolCallingManager,
    // so tool calls in the manual loop are also logged automatically.
    private final ToolCallingManager toolCallingManager;

    public ManualToolController(ChatClientProvider provider, ToolCallingManager toolCallingManager) {
        this.provider = provider;
        this.toolCallingManager = toolCallingManager;
    }

    /**
     * STANDARD (framework-controlled) - for comparison.
     * Spring AI handles everything automatically in the background.
     */
    @GetMapping("/auto")
    public String autoExecution(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new CalculatorTools(), new StockTools(), new DateTimeTools())
                .call()
                .content();
    }

    /**
     * USER-CONTROLLED execution - you own the tool-calling loop.
     * Key: internalToolExecutionEnabled(false) tells Spring AI:
     *   "Don't auto-execute tools - I'll handle it myself."
     */
    @GetMapping("/controlled")
    public String manualExecution(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        var tools = ToolCallbacks.from(
                new CalculatorTools(),
                new StockTools(),
                new DateTimeTools()
        );

        // ToolCallingChatOptions with internal execution DISABLED
        var chatOptions = ToolCallingChatOptions.builder()
                .toolCallbacks(tools)
                .internalToolExecutionEnabled(false)  // <-- I take control
                .build();

        var chatModel = this.provider.getModel(provider);
        Prompt prompt = new Prompt(q, chatOptions);

        System.out.println("\n=== MANUAL TOOL EXECUTION START ===");
        System.out.println("User question: " + q);

        int iteration = 0;
        ChatResponse chatResponse = chatModel.call(prompt);

        // THE MANUAL LOOP - keep going while the model wants to call tools
        while (chatResponse.hasToolCalls()) {
            iteration++;
            System.out.println("\n--- Iteration " + iteration + " ---");
            System.out.println("Model wants to call tools: " + extractToolNames(chatResponse));

            // HERE you can:
            // 1. Log or audit the tool call
            // 2. Check authorization before executing
            // 3. Rate limit tool calls
            // 4. Modify or mock tool results

            // Execute the tools - ToolCallingManager finds and runs the right methods
            ToolExecutionResult executionResult = toolCallingManager.executeToolCalls(prompt, chatResponse);

            System.out.println("Tool execution complete. Sending results back to model.");

            // Build next prompt with full conversation history
            // The history includes: original question + model's tool request + tool results
            prompt = new Prompt(executionResult.conversationHistory(), chatOptions);

            // Call model again with tool results in context
            chatResponse = chatModel.call(prompt);
        }

        System.out.println("\n=== MANUAL TOOL EXECUTION END (iterations: " + iteration + ") ===\n");

        return chatResponse.getResult().getOutput().getText();
    }

    private String extractToolNames(ChatResponse response) {
        try {
            return response.getResult().getOutput().getToolCalls().stream()
                    .map(tc -> tc.name())
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("none");
        } catch (Exception e) {
            return "unknown";
        }
    }
}
