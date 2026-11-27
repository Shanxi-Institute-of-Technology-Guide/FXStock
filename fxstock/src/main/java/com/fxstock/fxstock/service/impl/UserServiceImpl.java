package com.fxstock.fxstock.service.impl;

import com.fxstock.fxstock.entity.User;
import com.fxstock.fxstock.exception.ConflictException;
import com.fxstock.fxstock.repository.HoldingRepository;
import com.fxstock.fxstock.repository.UserRepository;
import com.fxstock.fxstock.service.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final HoldingRepository holdingRepository;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           HoldingRepository holdingRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.holdingRepository = holdingRepository;
    }

    /**
     * Usernames are case-insensitive: "Alice" and "alice" are the same account.
     * Storing them in lower case keeps this true on every database (MySQL compares
     * case-insensitively by default, H2 doesn't).
     */
    public static String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public User register(User user) {
        if (user == null || isBlank(user.getUsername()) || isBlank(user.getPassword())) {
            throw new IllegalArgumentException("Username and password are required");
        }
        String username = normalizeUsername(user.getUsername());
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Username is already taken");
        }

        user.setId(null);
        user.setUsername(username);
        user.setActive(true);
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    @Override
    public Optional<User> login(String username, String password) {
        if (isBlank(username) || isBlank(password)) {
            return Optional.empty();
        }
        return userRepository.findByUsername(normalizeUsername(username))
                .filter(User::isActive)
                .filter(user -> passwordEncoder.matches(password, user.getPassword()));
    }

    @Override
    @Transactional
    public boolean deleteByUsername(String username) {
        if (isBlank(username)) {
            return false;
        }
        return userRepository.findByUsername(normalizeUsername(username))
                .map(user -> {
                    if (holdingRepository.existsByUser(user)) {
                        throw new ConflictException("Sell all your shares before deleting your account");
                    }
                    userRepository.delete(user);
                    return true;
                })
                .orElse(false);
    }

    @Override
    public boolean logout(String username) {
        // The HTTP session itself is ended by the controller; here we only confirm
        // the logged-in user still exists. Add per-user logout work here later
        // (e.g. recording a last-logout time or revoking tokens).
        if (isBlank(username)) {
            return false;
        }
        return userRepository.existsByUsername(normalizeUsername(username));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
