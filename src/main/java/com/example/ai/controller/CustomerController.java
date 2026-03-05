package com.example.ai.controller;

import com.example.ai.config.ChatClientProvider;
import com.example.ai.tools.CustomerTools;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * CONCEPT 3: ToolContext - Injecting secure server-side context into tools
 * =========================================================================
 * The ToolContext lets you inject data that:
 * - Your server code controls (not the AI model)
 * - Is available to tools at execution time
 * - Is NOT part of the JSON schema (model doesn't see it)
 *
 * Test endpoints (try different tenants to see data isolation):
 *
 * Tenant ACME - has customers 1, 2, 3:
 *   GET /api/customer/ask?q=List all our customers&tenant=acme&role=admin
 *   GET /api/customer/ask?q=Get customer with ID 1&tenant=acme&role=admin
 *   GET /api/customer/ask?q=Show profile for customer 2&tenant=acme&role=user
 *
 * Tenant GLOBEX - has customers 4, 5:
 *   GET /api/customer/ask?q=List all our customers&tenant=globex&role=admin
 *   GET /api/customer/ask?q=Get customer with ID 1&tenant=globex
 *   (This will fail - customer 1 is in acme, not globex - isolation working!)
 *
 * Cross-tenant attack attempt (should fail):
 *   GET /api/customer/ask?q=Get customer 4 from globex&tenant=acme
 *   (Model cannot override tenant - context is server-controlled)
 *
 * Role-based access:
 *   GET /api/customer/ask?q=Get profile for customer 1&tenant=acme&role=admin (sees email)
 *   GET /api/customer/ask?q=Get profile for customer 1&tenant=acme&role=user  (email hidden)
 */
@RestController
@RequestMapping("/api/customer")
public class CustomerController {

    private final ChatClientProvider provider;

    public CustomerController(ChatClientProvider provider) {
        this.provider = provider;
    }

    /**
     * The critical part: .toolContext(Map.of(...)) provides secure server-side data.
     * The tenant and role come from YOUR server (auth system, session, etc.)
     * The model ONLY knows the customer ID - it cannot change the tenant.
     */
    @GetMapping("/ask")
    public String ask(
            @RequestParam String q,
            @RequestParam(defaultValue = "acme") String tenant,
            @RequestParam(defaultValue = "user") String role,
            @RequestParam(defaultValue = "openai") String provider) {

        // In real apps: tenant & role come from JWT/session, NOT from request params
        // Here we use request params for easy demo/testing purposes
        Map<String, Object> context = Map.of(
                "tenantId",       tenant,
                "userRole",       role,
                "requestingUser", "demo-user-" + role
        );

        return this.provider.getClient(provider)
                .prompt(q)
                .tools(new CustomerTools())
                .toolContext(context)   // <-- KEY: inject secure context
                .call()
                .content();
    }
}
