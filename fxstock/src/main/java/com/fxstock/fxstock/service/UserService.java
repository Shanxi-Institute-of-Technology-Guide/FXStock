package com.fxstock.fxstock.service;

import com.fxstock.fxstock.entity.User;

public interface UserService {
    User register(User user);

    boolean login(String username, String password);

    boolean deleteByUsername(String username);
}
