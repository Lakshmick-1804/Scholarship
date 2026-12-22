package com.scholarshipfinder.dto;

import jakarta.validation.constraints.*;

public final class AuthDtos {
    private AuthDtos() { }

    public record RegisterRequest(
            @NotBlank(message = "Enter your full name") @Size(max = 100, message = "Name is too long") String fullName,
            @NotBlank(message = "Enter your email")
            @Size(max = 150, message = "Email is too long")
            @Pattern(regexp = "^[A-Za-z0-9._%+-]+@gmail\\.com$", message = "Email must end with @gmail.com") String email,
            @NotNull(message = "Enter a password") @Size(min = 8, message = "Password must be at least 8 characters") String password,
            @NotNull(message = "Confirm your password") String confirmPassword) { }

    public record LoginRequest(
            @NotBlank(message = "Enter your email") String email,
            @NotBlank(message = "Enter your password") String password) { }

    public record ForgotRequest(@NotBlank(message = "Enter your email") String email) { }

    public record ResetRequest(
            @NotBlank(message = "Reset token is missing") String token,
            @NotNull(message = "Enter a password") @Size(min = 8, message = "Password must be at least 8 characters") String password,
            @NotNull(message = "Confirm your password") String confirmPassword) { }

    public record UserResponse(Long id, String fullName, String email, String role) { }
}
