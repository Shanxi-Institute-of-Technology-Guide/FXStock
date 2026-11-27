package com.fxstock.fxstock.service.impl;

import com.fxstock.fxstock.api.response.HoldingResponse;
import com.fxstock.fxstock.entity.Holding;
import com.fxstock.fxstock.entity.Stock;
import com.fxstock.fxstock.entity.User;
import com.fxstock.fxstock.exception.ConflictException;
import com.fxstock.fxstock.exception.NotFoundException;
import com.fxstock.fxstock.repository.HoldingRepository;
import com.fxstock.fxstock.repository.StockRepository;
import com.fxstock.fxstock.repository.UserRepository;
import com.fxstock.fxstock.service.HoldingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

@Service
public class HoldingServiceImpl implements HoldingService {

    private final HoldingRepository holdingRepository;
    private final StockRepository stockRepository;
    private final UserRepository userRepository;

    public HoldingServiceImpl(HoldingRepository holdingRepository,
                              StockRepository stockRepository,
                              UserRepository userRepository) {
        this.holdingRepository = holdingRepository;
        this.stockRepository = stockRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<HoldingResponse> findByUsername(String username) {
        User user = findUser(username);
        return holdingRepository.findAllByUserWithStock(user).stream()
                .map(HoldingResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public HoldingResponse buy(String username, String symbol, Long quantity) {
        requirePositive(quantity);
        User user = findUser(username);
        Stock stock = lockStock(symbol);

        long available = stock.getTotalShares() - holdingRepository.sumQuantityByStock(stock);
        if (quantity > available) {
            throw new ConflictException(
                    "Only " + available + " shares of " + stock.getSymbol() + " are available");
        }

        BigDecimal price = stock.getPrice();
        Holding holding = holdingRepository.findByUserAndStock(user, stock).orElse(null);
        if (holding == null) {
            holding = new Holding();
            holding.setUser(user);
            holding.setStock(stock);
            holding.setQuantity(quantity);
            holding.setAverageCost(price);
        } else {
            // New average = (old total cost + cost of this buy) / new quantity
            long newQuantity = holding.getQuantity() + quantity;
            BigDecimal totalCost = holding.getAverageCost()
                    .multiply(BigDecimal.valueOf(holding.getQuantity()))
                    .add(price.multiply(BigDecimal.valueOf(quantity)));
            holding.setQuantity(newQuantity);
            holding.setAverageCost(
                    totalCost.divide(BigDecimal.valueOf(newQuantity), 4, RoundingMode.HALF_UP));
        }
        return HoldingResponse.from(holdingRepository.save(holding));
    }

    @Override
    @Transactional
    public HoldingResponse sell(String username, String symbol, Long quantity) {
        requirePositive(quantity);
        User user = findUser(username);
        Stock stock = lockStock(symbol);

        Holding holding = holdingRepository.findByUserAndStock(user, stock)
                .orElseThrow(() -> new ConflictException(
                        "You don't own any shares of " + stock.getSymbol()));
        if (quantity > holding.getQuantity()) {
            throw new ConflictException(
                    "You only own " + holding.getQuantity() + " shares of " + stock.getSymbol());
        }

        long remaining = holding.getQuantity() - quantity;
        if (remaining == 0) {
            holdingRepository.delete(holding);
            return HoldingResponse.empty(stock);
        }
        // Selling doesn't change the average cost of the shares that are left.
        holding.setQuantity(remaining);
        return HoldingResponse.from(holdingRepository.save(holding));
    }

    private User findUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private Stock lockStock(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            throw new IllegalArgumentException("Symbol is required");
        }
        String normalized = symbol.trim().toUpperCase(Locale.ROOT);
        return stockRepository.findBySymbolForUpdate(normalized)
                .orElseThrow(() -> new NotFoundException("Stock not found: " + normalized));
    }

    private static void requirePositive(Long quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
    }
}
