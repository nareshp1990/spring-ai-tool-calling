package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.tools.SearchTools;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONCEPT 4: returnDirect - Bypassing model post-processing
 * ==========================================================
 *
 * Test endpoints to see the difference between returnDirect=true and false:
 *
 * returnDirect=true (knowledge base - exact text preserved):
 *   GET /api/search/knowledge?q=What is your refund policy?
 *   GET /api/search/knowledge?q=How does shipping work?
 *   GET /api/search/knowledge?q=How do I manage my account?
 *   → Notice: response is the EXACT document text, no model paraphrasing
 *
 * returnDirect=false (product search - model reformats it):
 *   GET /api/search/products?q=Show me laptops available
 *   GET /api/search/products?q=What phones do you have?
 *   → Notice: model reformats the product list into a nice response
 *
 * Key observation: Compare the responses! Knowledge base returns raw policy text.
 * Product search returns a model-formatted, conversational response.
 */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final ChatClientProvider provider;

    public SearchController(ChatClientProvider provider) {
        this.provider = provider;
    }

    /**
     * Uses searchKnowledgeBase tool which has returnDirect=true.
     * The tool result is returned AS-IS without model post-processing.
     * Perfect for RAG: the retrieved content reaches the user unmodified.
     */
    @GetMapping("/knowledge")
    public String searchKnowledge(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new SearchTools())
                .call()
                .content();
    }

    /**
     * Uses searchProducts tool which has returnDirect=false (default).
     * The model receives the tool result and writes a friendly response.
     * The user gets a conversational reply, not raw data.
     */
    @GetMapping("/products")
    public String searchProducts(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new SearchTools())
                .call()
                .content();
    }

    /**
     * Both tools available - model picks based on question.
     * GET /api/search/ask?q=What's your refund policy and do you have any laptops?
     */
    @GetMapping("/ask")
    public String ask(
            @RequestParam String q,
            @RequestParam(defaultValue = "openai") String provider) {

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new SearchTools())
                .call()
                .content();
    }
}
