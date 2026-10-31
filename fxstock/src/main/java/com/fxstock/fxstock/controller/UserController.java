package com.fxstock.fxstock.controller;

import com.fxstock.fxstock.api.Result;
import com.fxstock.fxstock.entity.User;
import com.fxstock.fxstock.service.UserService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;



@RestController
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/login")
    public Result<String> login(@RequestBody User credentials) {
        if (credentials == null
                || !userService.login(credentials.getUsername(), credentials.getPassword())) {
            return Result.failure("Invalid username or password");
        }
        return Result.success("Login successful");
    }

    @PostMapping("/register")
    public Result<String> register(@RequestBody User user) {
        try {
            userService.register(user);
            return Result.success("Registration successful");
        } catch (IllegalArgumentException exception) {
            return Result.failure(exception.getMessage());
        }
    }

    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String username) {
        if (userService.deleteByUsername(username)) {
            return Result.success("User deleted");
        }
        return Result.failure("User not found");
    }
}
