package com.daniel.expensetracker.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @Size(max = 120) String fullName,
            @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code") String baseCurrency,
            @Size(max = 50) String timezone
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UpdateProfileRequest(
            @Size(max = 120) String fullName,
            @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code") String baseCurrency,
            @Size(max = 50) String timezone
    ) {}

    public record UserProfileResponse(
            Long id,
            String email,
            String fullName,
            String baseCurrency,
            String timezone,
            OffsetDateTime createdAt
    ) {}

    public record AuthResponse(
            String token,
            UserProfileResponse user
    ) {}
}
