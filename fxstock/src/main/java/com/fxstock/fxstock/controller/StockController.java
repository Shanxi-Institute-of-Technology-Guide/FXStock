package com.fxstock.fxstock.controller;

import com.fxstock.fxstock.api.Result;
import com.fxstock.fxstock.api.request.CreateStockRequest;
import com.fxstock.fxstock.entity.Stock;
import com.fxstock.fxstock.security.LoginRequired;
import com.fxstock.fxstock.service.StockService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

// Errors thrown by the service are turned into responses by GlobalExceptionHandler.
@RestController
@RequestMapping("/stocks")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @GetMapping
    public Result<List<Stock>> list() {
        return Result.success(stockService.findAll());
    }

    @GetMapping("/{symbol}")
    public Result<Stock> get(@PathVariable String symbol) {
        return Result.success(stockService.findBySymbol(symbol));
    }

    @LoginRequired
    @PostMapping
    public Result<Stock> create(@Valid @RequestBody CreateStockRequest request) {
        return Result.success(stockService.create(request));
    }

    @LoginRequired
    @PutMapping("/{symbol}/price")
    public Result<Stock> updatePrice(@PathVariable String symbol, @RequestParam BigDecimal price) {
        return Result.success(stockService.updatePrice(symbol, price));
    }

    @LoginRequired
    @DeleteMapping("/{symbol}")
    public Result<String> delete(@PathVariable String symbol) {
        stockService.deleteBySymbol(symbol);
        return Result.success("Stock deleted");
    }
}
