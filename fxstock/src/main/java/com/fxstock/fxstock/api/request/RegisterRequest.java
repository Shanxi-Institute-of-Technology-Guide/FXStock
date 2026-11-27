package com.fxstock.fxstock.api.request;

import com.fxstock.fxstock.entity.enums.Gender;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Username is required")
        @Pattern(regexp = "[A-Za-z0-9_.-]{3,50}",
                message = "Username must be 3-50 letters, digits, '.', '_' or '-'")
        String username,

        // BCrypt only uses the first 72 bytes of a password.
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
        String password,

        @Email(message = "Email is not valid")
        @Size(max = 255, message = "Email is too long")
        String email,

        Gender gender,

        @Size(max = 30, message = "Phone number is too long")
        String phoneNumber,

        @Size(max = 255, message = "Address is too long")
        String address) {
}
