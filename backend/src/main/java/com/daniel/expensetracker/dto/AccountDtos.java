package com.daniel.expensetracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class AccountDtos {
    private AccountDtos() {}

    public record AccountRequest(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Pattern(regexp = "^(bank|cash|mobile_money|card|savings)$",
                    message = "Account type must be bank, cash, mobile_money, card, or savings") String type,
            @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code") String currency,
            @NotNull BigDecimal openingBalance,
            Boolean active
    ) {}

    public record AccountResponse(
            Long id,
            String name,
            String type,
            String currency,
            BigDecimal openingBalance,
            BigDecimal balance,
            boolean active,
            OffsetDateTime createdAt
    ) {}
}
