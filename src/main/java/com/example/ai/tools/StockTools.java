package com.example.ai.tools;

import com.example.ai.model.StockInfo;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * CONCEPT 6: Multiple @Tool methods in one class (used in MultiTool examples)
 * =============================================================================
 * A single POJO can have multiple @Tool methods.
 * When you pass an instance to .tools(new StockTools()), ALL @Tool methods get registered.
 *
 * This is useful for grouping related tools into a logical "service" class.
 * The model will pick the right tool based on the user's request.
 */
public class StockTools {

    private static final Map<String, StockInfo> STOCK_DB = Map.of(
            "AAPL", new StockInfo("AAPL", "Apple Inc.",   182.50, 1.25, 0.69, "USD",
                    List.of(182.50, 181.25, 180.10, 179.80, 181.00)),
            "GOOGL", new StockInfo("GOOGL", "Alphabet Inc.", 142.30, -0.80, -0.56, "USD",
                    List.of(142.30, 143.10, 141.90, 140.50, 142.00)),
            "MSFT", new StockInfo("MSFT", "Microsoft Corp.", 415.20, 3.40, 0.83, "USD",
                    List.of(415.20, 411.80, 408.50, 412.30, 410.00)),
            "TSLA", new StockInfo("TSLA", "Tesla Inc.", 202.64, -5.20, -2.50, "USD",
                    List.of(202.64, 207.84, 210.20, 205.10, 198.90)),
            "AMZN", new StockInfo("AMZN", "Amazon.com Inc.", 178.75, 2.15, 1.22, "USD",
                    List.of(178.75, 176.60, 174.20, 177.30, 175.80))
    );

    @Tool(description = "Get the current stock price and daily change for a given ticker symbol.")
    public StockInfo getStockPrice(
            @ToolParam(description = "Stock ticker symbol, e.g. 'AAPL', 'GOOGL', 'MSFT', 'TSLA', 'AMZN'")
            String symbol) {

        StockInfo stock = STOCK_DB.get(symbol.toUpperCase());
        if (stock == null) {
            throw new IllegalArgumentException("Unknown stock symbol: " + symbol +
                    ". Known symbols: " + String.join(", ", STOCK_DB.keySet()));
        }
        return stock;
    }

    @Tool(description = "Get historical closing prices for a stock over recent trading days.")
    public String getStockHistory(
            @ToolParam(description = "Stock ticker symbol") String symbol,
            @ToolParam(description = "Number of historical days to retrieve, max 5") int days) {

        StockInfo stock = STOCK_DB.get(symbol.toUpperCase());
        if (stock == null) {
            throw new IllegalArgumentException("Unknown stock symbol: " + symbol);
        }

        List<Double> history = stock.history().subList(0, Math.min(days, stock.history().size()));
        StringBuilder sb = new StringBuilder(symbol + " last " + days + " days:\n");
        for (int i = 0; i < history.size(); i++) {
            sb.append("  Day ").append(i + 1).append(": $").append(history.get(i)).append("\n");
        }
        return sb.toString();
    }

    @Tool(description = "Compare stock performance between two symbols.")
    public String compareStocks(
            @ToolParam(description = "First stock ticker symbol") String symbol1,
            @ToolParam(description = "Second stock ticker symbol") String symbol2) {

        StockInfo s1 = getStockPrice(symbol1);
        StockInfo s2 = getStockPrice(symbol2);

        return String.format("%s ($%.2f, %+.2f%%) vs %s ($%.2f, %+.2f%%)",
                s1.symbol(), s1.currentPrice(), s1.changePercent(),
                s2.symbol(), s2.currentPrice(), s2.changePercent());
    }
}
