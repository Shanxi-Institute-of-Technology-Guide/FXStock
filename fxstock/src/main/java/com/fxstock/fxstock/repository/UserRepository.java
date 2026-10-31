package com.fxstock.fxstock.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import com.fxstock.fxstock.entity.User;


public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByPhoneNumber(String phoneNumber);

    void deleteByUsername(String username);
}
