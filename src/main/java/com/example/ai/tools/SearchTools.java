package com.example.ai.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;
import java.util.Map;

/**
 * CONCEPT 4: returnDirect - Bypass the Model's Response Rewriting
 * ================================================================
 * Normal tool flow:  User → Model → [tool call] → Tool Result → Model → Final Response
 * returnDirect flow: User → Model → [tool call] → Tool Result → Caller (skips model!)
 *
 * When returnDirect = true:
 * - The tool's output is returned DIRECTLY to the caller
 * - The model does NOT get to rewrite/summarize the tool's response
 * - Useful for: RAG (retrieval-augmented generation), structured data that shouldn't
 *   be paraphrased, terminating reasoning loops early
 *
 * Key use cases:
 * 1. RAG: You've retrieved exact document content - don't let model paraphrase it
 * 2. Structured responses: Return JSON/structured data as-is
 * 3. Tool chains that should stop after retrieval
 */
public class SearchTools {

    // Mock knowledge base
    private static final Map<String, String> KNOWLEDGE_BASE = Map.of(
            "refund policy", """
                    REFUND POLICY (v2.1):
                    - Items can be returned within 30 days of purchase
                    - Electronics: 15-day return window
                    - Software licenses: Non-refundable after download
                    - Process: email support@company.com with order ID
                    - Refunds processed within 5-7 business days""",

            "shipping", """
                    SHIPPING INFORMATION:
                    - Standard shipping: 5-7 business days ($4.99)
                    - Express shipping: 2-3 business days ($12.99)
                    - Overnight: Next business day ($24.99)
                    - Free shipping on orders over $50
                    - International: 10-14 business days (rates vary)""",

            "account", """
                    ACCOUNT MANAGEMENT:
                    - Password reset: Visit /forgot-password
                    - Email changes require verification from old email
                    - Account deletion: Permanent, cannot be undone
                    - Data export: Available in Settings > Privacy
                    - Two-factor auth: Recommended, supports TOTP/SMS"""
    );

    // -----------------------------------------------------------------------
    // Example 4a: returnDirect = true for RAG-style retrieval
    // The exact document text is returned as-is, model cannot paraphrase it
    // This preserves accuracy of policy documents, legal text, etc.
    // -----------------------------------------------------------------------
    @Tool(
        description = "Search the company knowledge base for policies and information.",
        returnDirect = true   // <-- key: result goes directly to caller, no model rewrite
    )
    public String searchKnowledgeBase(
            @ToolParam(description = "Search query, e.g. 'refund policy', 'shipping', 'account'")
            String query) {

        // Find the best matching document
        return KNOWLEDGE_BASE.entrySet().stream()
                .filter(e -> query.toLowerCase().contains(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse("No documentation found for: " + query +
                        ". Available topics: " + String.join(", ", KNOWLEDGE_BASE.keySet()));
    }

    // -----------------------------------------------------------------------
    // Example 4b: Normal tool (returnDirect = false, the default)
    // Compare: model WILL rewrite/summarize this result
    // -----------------------------------------------------------------------
    @Tool(description = "Search for product information. The model will format the response.")
    // returnDirect defaults to false - model processes the result
    public List<String> searchProducts(
            @ToolParam(description = "Product category or name to search for") String query) {

        Map<String, List<String>> products = Map.of(
                "laptop", List.of("ProBook 450 - $899", "EliteBook 840 - $1299", "ZBook 15 - $1599"),
                "phone",  List.of("Galaxy S24 - $799", "iPhone 15 - $999", "Pixel 8 - $699"),
                "tablet", List.of("iPad Air - $599", "Galaxy Tab S9 - $699", "Surface Pro - $999")
        );

        return products.entrySet().stream()
                .filter(e -> query.toLowerCase().contains(e.getKey()))
                .flatMap(e -> e.getValue().stream())
                .toList();
    }
}
