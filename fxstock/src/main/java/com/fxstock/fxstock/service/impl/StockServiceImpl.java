package com.fxstock.fxstock.service.impl;

import com.fxstock.fxstock.api.request.CreateStockRequest;
import com.fxstock.fxstock.entity.Stock;
import com.fxstock.fxstock.exception.ConflictException;
import com.fxstock.fxstock.exception.NotFoundException;
import com.fxstock.fxstock.repository.HoldingRepository;
import com.fxstock.fxstock.repository.StockRepository;
import com.fxstock.fxstock.service.StockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class StockServiceImpl implements StockService {

    /** Matches the price column: precision 19, scale 4. */
    private static final int PRICE_DECIMALS = 4;
    private static final int PRICE_INTEGER_DIGITS = 15;

    private final StockRepository stockRepository;
    private final HoldingRepository holdingRepository;

    public StockServiceImpl(StockRepository stockRepository, HoldingRepository holdingRepository) {
        this.stockRepository = stockRepository;
        this.holdingRepository = holdingRepository;
    }

    @Override
    public Stock create(CreateStockRequest request) {
        if (request == null || isBlank(request.symbol()) || isBlank(request.name())) {
            throw new IllegalArgumentException("Symbol and name are required");
        }
        if (request.totalShares() == null || request.totalShares() <= 0) {
            throw new IllegalArgumentException("Total shares must be positive");
        }
        requireValidPrice(request.price());

        String symbol = normalize(request.symbol());
        if (stockRepository.existsBySymbol(symbol)) {
            throw new ConflictException("Stock " + symbol + " already exists");
        }

        Stock stock = new Stock();
        stock.setSymbol(symbol);
        stock.setName(request.name().trim());
        stock.setPrice(request.price());
        stock.setTotalShares(request.totalShares());
        return stockRepository.save(stock);
    }

    @Override
    public List<Stock> findAll() {
        return stockRepository.findAll();
    }

    @Override
    public Stock findBySymbol(String symbol) {
        if (isBlank(symbol)) {
            throw new IllegalArgumentException("Symbol is required");
        }
        String normalized = normalize(symbol);
        return stockRepository.findBySymbol(normalized)
                .orElseThrow(() -> new NotFoundException("Stock not found: " + normalized));
    }

    @Override
    @Transactional
    public Stock updatePrice(String symbol, BigDecimal newPrice) {
        requireValidPrice(newPrice);
        Stock stock = findBySymbol(symbol);
        stock.setPrice(newPrice);
        return stockRepository.save(stock);
    }

    @Override
    @Transactional
    public void deleteBySymbol(String symbol) {
        if (isBlank(symbol)) {
            throw new IllegalArgumentException("Symbol is required");
        }
        String normalized = normalize(symbol);
        // Lock the row so nobody can buy this stock between the check and the delete.
        Stock stock = stockRepository.findBySymbolForUpdate(normalized)
                .orElseThrow(() -> new NotFoundException("Stock not found: " + normalized));
        if (holdingRepository.existsByStock(stock)) {
            throw new ConflictException("Cannot delete " + normalized + ": users still hold its shares");
        }
        stockRepository.delete(stock);
    }

    /** Rejects prices the database column can't store exactly. */
    private static void requireValidPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }
        BigDecimal stripped = price.stripTrailingZeros();
        if (stripped.scale() > PRICE_DECIMALS) {
            throw new IllegalArgumentException("Price can have at most " + PRICE_DECIMALS + " decimal places");
        }
        if (stripped.precision() - stripped.scale() > PRICE_INTEGER_DIGITS) {
            throw new IllegalArgumentException("Price is too large");
        }
    }

    private static String normalize(String symbol) {
        return symbol.trim().toUpperCase(Locale.ROOT);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
