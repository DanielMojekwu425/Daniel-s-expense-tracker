package com.daniel.expensetracker.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class TransactionDtos {
    private TransactionDtos() {}

    public record TransactionRequest(
            @NotBlank @Pattern(regexp = "^(income|expense|transfer)$",
                    message = "Type must be income, expense, or transfer") String type,
            @NotNull @DecimalMin(value = "0.01", message = "Amount must be greater than 0") BigDecimal amount,
            @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code") String currency,
            @NotNull Long accountId,
            Long toAccountId,
            Long categoryId,
            @NotBlank @Size(max = 150) String title,
            String description,
            @Size(max = 120) String counterparty,
            @Size(max = 100) String paymentRef,
            @NotNull OffsetDateTime occurredAt,
            List<String> tags
    ) {}

    public record TransactionResponse(
            Long id,
            String type,
            BigDecimal amount,
            String currency,
            Long accountId,
            String accountName,
            Long toAccountId,
            String toAccountName,
            Long categoryId,
            String categoryName,
            String title,
            String description,
            String counterparty,
            String paymentRef,
            OffsetDateTime occurredAt,
            Long recurringRuleId,
            List<String> tags,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {}

    public record TransactionPageResponse(
            List<TransactionResponse> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {}
}
