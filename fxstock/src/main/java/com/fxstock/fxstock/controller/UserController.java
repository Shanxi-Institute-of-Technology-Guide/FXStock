package com.fxstock.fxstock.controller;

import com.fxstock.fxstock.api.Result;
import com.fxstock.fxstock.api.request.LoginRequest;
import com.fxstock.fxstock.api.request.RegisterRequest;
import com.fxstock.fxstock.entity.User;
import com.fxstock.fxstock.security.LoginInterceptor;
import com.fxstock.fxstock.security.LoginRequired;
import com.fxstock.fxstock.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.SessionAttribute;

import java.util.Optional;

// Errors thrown by the service are turned into responses by GlobalExceptionHandler.
@RestController
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/login")
    public ResponseEntity<Result<String>> login(@RequestBody LoginRequest credentials,
                                                HttpServletRequest request) {
        Optional<User> user = credentials == null
                ? Optional.empty()
                : userService.login(credentials.username(), credentials.password());
        if (user.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Result.failure("Invalid username or password"));
        }

        // Discard any existing session and start a fresh one (prevents session fixation).
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        // Store the name as saved in the database, not as typed.
        session.setAttribute(LoginInterceptor.SESSION_USER, user.get().getUsername());

        return ResponseEntity.ok(Result.success("Login successful"));
    }

    @PostMapping("/register")
    public Result<String> register(@Valid @RequestBody RegisterRequest request) {
        User user = new User();
        user.setUsername(request.username());
        user.setPassword(request.password());
        user.setEmail(request.email());
        user.setGender(request.gender());
        user.setPhoneNumber(request.phoneNumber());
        user.setAddress(request.address());
        userService.register(user);
        return Result.success("Registration successful");
    }

    /** Deletes the logged-in user's own account and ends their session. */
    @LoginRequired
    @DeleteMapping("/delete")
    public ResponseEntity<Result<String>> delete(
            @RequestParam String username,
            @SessionAttribute(LoginInterceptor.SESSION_USER) String currentUser,
            HttpSession session) {
        if (!username.trim().equalsIgnoreCase(currentUser)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Result.failure("You can only delete your own account"));
        }
        if (!userService.deleteByUsername(currentUser)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Result.failure("User not found"));
        }
        session.invalidate();
        return ResponseEntity.ok(Result.success("User deleted"));
    }

    /**
     * Returns the logged-in username. Always 200, with success=false when logged out,
     * so the frontend can check the session without an error in the browser console.
     */
    @GetMapping("/me")
    public Result<String> me(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object username = session == null ? null : session.getAttribute(LoginInterceptor.SESSION_USER);
        if (username == null) {
            return Result.failure("Not logged in");
        }
        return Result.success((String) username);
    }

    @PostMapping("/logout")
    public ResponseEntity<Result<String>> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String username = session == null
                ? null
                : (String) session.getAttribute(LoginInterceptor.SESSION_USER);
        if (username == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Result.failure("Not logged in"));
        }

        userService.logout(username);
        session.invalidate();
        return ResponseEntity.ok(Result.success("Logout successful"));
    }

}
