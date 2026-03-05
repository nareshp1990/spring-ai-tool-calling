package com.example.ai.model;

/**
 * Customer domain model used in ToolContext examples.
 * Demonstrates multi-tenant data isolation via ToolContext.
 */
public record Customer(
        Long id,
        String name,
        String email,
        String tier,     // "gold", "silver", "bronze"
        String tenantId  // Which tenant this customer belongs to
) {}
