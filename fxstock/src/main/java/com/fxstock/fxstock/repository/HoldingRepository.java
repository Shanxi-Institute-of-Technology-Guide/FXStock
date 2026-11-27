package com.fxstock.fxstock.repository;

import com.fxstock.fxstock.entity.Holding;
import com.fxstock.fxstock.entity.Stock;
import com.fxstock.fxstock.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface HoldingRepository extends JpaRepository<Holding, Long> {
    Optional<Holding> findByUserAndStock(User user, Stock stock);

    @Query("select h from Holding h join fetch h.stock where h.user = :user order by h.stock.symbol")
    List<Holding> findAllByUserWithStock(@Param("user") User user);

    @Query("select coalesce(sum(h.quantity), 0) from Holding h where h.stock = :stock")
    long sumQuantityByStock(@Param("stock") Stock stock);

    boolean existsByStock(Stock stock);

    boolean existsByUser(User user);
}
