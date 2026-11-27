package com.fxstock.fxstock.repository;

import com.fxstock.fxstock.entity.Stock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StockRepository extends JpaRepository<Stock, Long> {
    Optional<Stock> findBySymbol(String symbol);

    boolean existsBySymbol(String symbol);

    /**
     * Loads a stock and locks its row until the transaction ends, so trades on the
     * same stock run one at a time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stock s where s.symbol = :symbol")
    Optional<Stock> findBySymbolForUpdate(@Param("symbol") String symbol);
}
