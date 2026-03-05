package com.example.ai.tools;

import com.example.ai.model.Customer;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.chat.model.ToolContext;

import java.util.List;
import java.util.Map;

/**
 * CONCEPT 3: ToolContext - Injecting User-Controlled Data
 * =========================================================
 * Problem: Sometimes tools need contextual info (tenant ID, user session,
 * auth token, user preferences) that should NOT be sent to the AI model.
 * You wouldn't want the model to see your auth tokens!
 *
 * Solution: ToolContext lets you inject data that's:
 * - Passed at call-time by YOUR code, not by the model
 * - Not visible to the AI model (not in the JSON schema)
 * - Available to tool methods at execution time
 *
 * Usage in your method: declare ToolContext as the LAST parameter.
 * Spring AI automatically injects it - the model never knows it exists.
 *
 * Use cases:
 * - Multi-tenancy (tenant ID)
 * - Auth context (user roles, tokens)
 * - Request correlation (trace IDs)
 * - User preferences injected server-side
 */
public class CustomerTools {

    // Mock multi-tenant customer database
    private static final Map<String, List<Customer>> TENANT_DB = Map.of(
            "acme", List.of(
                    new Customer(1L, "Alice Smith",   "alice@acme.com",   "gold",   "acme"),
                    new Customer(2L, "Bob Jones",     "bob@acme.com",     "silver", "acme"),
                    new Customer(3L, "Charlie Brown", "charlie@acme.com", "bronze", "acme")
            ),
            "globex", List.of(
                    new Customer(4L, "Diana Prince",  "diana@globex.com",  "gold",   "globex"),
                    new Customer(5L, "Edward Norton", "edward@globex.com", "silver", "globex")
            )
    );

    // -----------------------------------------------------------------------
    // Example 3a: ToolContext for multi-tenant isolation
    // The model provides 'id', but 'tenantId' comes securely from ToolContext
    // This prevents the model from accessing other tenants' data
    // -----------------------------------------------------------------------
    @Tool(description = "Look up a customer by their ID. Returns name, email, and tier.")
    public Customer getCustomerById(
            @ToolParam(description = "The numeric customer ID") Long id,
            ToolContext toolContext) {  // <-- NOT in JSON schema; model doesn't know about this

        // Extract tenant info from context - set by YOUR code, not the model
        String tenantId = (String) toolContext.getContext().get("tenantId");
        String requestingUser = (String) toolContext.getContext().getOrDefault("requestingUser", "anonymous");

        System.out.println("[AUDIT] User '" + requestingUser + "' querying customer " + id + " in tenant " + tenantId);

        List<Customer> tenantCustomers = TENANT_DB.getOrDefault(tenantId, List.of());
        return tenantCustomers.stream()
                .filter(c -> c.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(
                        "Customer " + id + " not found in tenant '" + tenantId + "'"
                ));
    }

    // -----------------------------------------------------------------------
    // Example 3b: ToolContext to filter results by tenant
    // Model just says "list customers" - it cannot manipulate which tenant it sees
    // -----------------------------------------------------------------------
    @Tool(description = "List all customers. Returns summary of all customers for the current organization.")
    public List<Customer> listCustomers(ToolContext toolContext) {

        String tenantId = (String) toolContext.getContext().get("tenantId");
        List<Customer> customers = TENANT_DB.getOrDefault(tenantId, List.of());

        System.out.println("[AUDIT] Listing " + customers.size() + " customers for tenant: " + tenantId);
        return customers;
    }

    // -----------------------------------------------------------------------
    // Example 3c: ToolContext for role-based access control
    // Only "admin" role can see email addresses
    // -----------------------------------------------------------------------
    @Tool(description = "Get full customer profile. Admin users see all details, regular users see limited info.")
    public String getCustomerProfile(
            @ToolParam(description = "The customer ID") Long id,
            ToolContext toolContext) {

        String tenantId = (String) toolContext.getContext().get("tenantId");
        String userRole = (String) toolContext.getContext().getOrDefault("userRole", "user");

        List<Customer> tenantCustomers = TENANT_DB.getOrDefault(tenantId, List.of());
        Customer customer = tenantCustomers.stream()
                .filter(c -> c.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Customer not found"));

        // Role-based data masking - handled in tool, model doesn't control this
        if ("admin".equals(userRole)) {
            return String.format("ID: %d, Name: %s, Email: %s, Tier: %s",
                    customer.id(), customer.name(), customer.email(), customer.tier());
        } else {
            return String.format("ID: %d, Name: %s, Tier: %s [email hidden - admin only]",
                    customer.id(), customer.name(), customer.tier());
        }
    }
}
