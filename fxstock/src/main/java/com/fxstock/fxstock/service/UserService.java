package com.fxstock.fxstock.service;

import com.fxstock.fxstock.entity.User;

import java.util.Optional;

public interface UserService {
    User register(User user);

    /** Returns the user if the credentials match an active account. */
    Optional<User> login(String username, String password);

    boolean deleteByUsername(String username);

    boolean logout(String username);
}
