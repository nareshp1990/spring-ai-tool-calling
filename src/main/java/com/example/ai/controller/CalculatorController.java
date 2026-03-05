package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.tools.CalculatorTools;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONCEPT 5: Error Handling in tool calls
 * =========================================
 *
 * Test endpoints - happy path:
 *   GET /api/calc/ask?q=What is 15 plus 27?
 *   GET /api/calc/ask?q=Multiply 8.5 by 12
 *   GET /api/calc/ask?q=What is 144 divided by 12?
 *   GET /api/calc/ask?q=What is 2 to the power of 10?
 *   GET /api/calc/ask?q=What is the average of 10, 20, 30, 40, 50?
 *
 * Test endpoints - error handling:
 *   GET /api/calc/ask?q=Divide 10 by 0
 *   → Model receives the RuntimeException message and explains it gracefully
 *   → You'll see: "I cannot divide by zero because..."
 *
 *   GET /api/calc/ask?q=What is the average of 10, abc, 30?
 *   → Model receives: "Invalid number in list: 'abc'"
 *   → Model responds with a helpful error explanation
 *
 * Compare with Ollama:
 *   GET /api/calc/ask?q=What is 15 plus 27?&provider=ollama
 */
@RestController
@RequestMapping("/api/calc")
public class CalculatorController {

    private final ChatClientProvider provider;

    public CalculatorController(ChatClientProvider provider) {
        this.provider = provider;
    }

    @GetMapping("/ask")
    public String ask(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        // All 5 calculator tools registered - model picks the right one
        // If division by zero: RuntimeException message goes to model, not caller
        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new CalculatorTools())
                .call()
                .content();
    }

    /**
     * Chain multiple calculations in one question.
     * The model may call multiple tools in sequence.
     *
     * GET /api/calc/chain?q=What is (10 + 5) * 3, and then divide that by 9?
     */
    @GetMapping("/chain")
    public String chain(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q + " Show all intermediate steps.")
                .tools(new CalculatorTools())
                .call()
                .content();
    }
}
