package com.daniel.expensetracker.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class RecurringRuleDtos {
    private RecurringRuleDtos() {}

    public record RecurringRuleRequest(
            @NotBlank @Pattern(regexp = "^(income|expense)$") String type,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
            @NotNull Long accountId,
            Long categoryId,
            @NotBlank @Size(max = 150) String title,
            @NotBlank @Pattern(regexp = "^(daily|weekly|monthly|yearly)$") String frequency,
            @NotNull LocalDate nextRunDate,
            LocalDate endDate,
            Boolean active
    ) {}

    public record RecurringRuleResponse(
            Long id,
            String type,
            BigDecimal amount,
            Long accountId,
            String accountName,
            Long categoryId,
            String categoryName,
            String title,
            String frequency,
            LocalDate nextRunDate,
            LocalDate endDate,
            boolean active
    ) {}
}
