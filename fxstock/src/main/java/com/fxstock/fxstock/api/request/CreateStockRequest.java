package com.fxstock.fxstock.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateStockRequest(
        // Only URL-safe characters, so /stocks/{symbol} can always reach the stock.
        @NotBlank(message = "Symbol is required")
        @Pattern(regexp = "\\s*[A-Za-z0-9.-]{1,10}\\s*",
                message = "Symbol must be 1-10 letters, digits, '.' or '-'")
        String symbol,

        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name is too long")
        String name,

        // Range and decimal places are checked in StockServiceImpl, which also
        // checks prices sent to the update-price endpoint.
        @NotNull(message = "Price is required")
        BigDecimal price,

        @NotNull(message = "Total shares is required")
        @Positive(message = "Total shares must be positive")
        Long totalShares) {
}
