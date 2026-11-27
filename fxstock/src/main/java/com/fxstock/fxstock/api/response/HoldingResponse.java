package com.fxstock.fxstock.api.response;

import com.fxstock.fxstock.entity.Holding;
import com.fxstock.fxstock.entity.Stock;

import java.math.BigDecimal;

public record HoldingResponse(
        String symbol,
        String name,
        long quantity,
        BigDecimal averageCost,
        BigDecimal currentPrice,
        BigDecimal marketValue,
        BigDecimal unrealizedProfit) {

    public static HoldingResponse from(Holding holding) {
        Stock stock = holding.getStock();
        BigDecimal quantity = BigDecimal.valueOf(holding.getQuantity());
        return new HoldingResponse(
                stock.getSymbol(),
                stock.getName(),
                holding.getQuantity(),
                holding.getAverageCost(),
                stock.getPrice(),
                stock.getPrice().multiply(quantity),
                stock.getPrice().subtract(holding.getAverageCost()).multiply(quantity));
    }

    /** What is left after selling every share of a stock. */
    public static HoldingResponse empty(Stock stock) {
        return new HoldingResponse(stock.getSymbol(), stock.getName(), 0,
                BigDecimal.ZERO, stock.getPrice(), BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
