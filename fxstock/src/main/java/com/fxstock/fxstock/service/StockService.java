package com.fxstock.fxstock.service;

import com.fxstock.fxstock.api.request.CreateStockRequest;
import com.fxstock.fxstock.entity.Stock;

import java.math.BigDecimal;
import java.util.List;

public interface StockService {
    Stock create(CreateStockRequest request);

    List<Stock> findAll();

    Stock findBySymbol(String symbol);

    Stock updatePrice(String symbol, BigDecimal newPrice);

    void deleteBySymbol(String symbol);
}
