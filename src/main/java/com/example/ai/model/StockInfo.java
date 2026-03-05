package com.example.ai.model;

import java.util.List;

/**
 * Stock data model. Used by StockTools to demo multiple @Tool methods in one class.
 */
public record StockInfo(
        String symbol,
        String companyName,
        double currentPrice,
        double change,
        double changePercent,
        String currency,
        List<Double> history   // daily close prices, recent first
) {}
