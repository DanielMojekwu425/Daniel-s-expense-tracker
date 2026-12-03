package com.daniel.expensetracker.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public final class BudgetDtos {
    private BudgetDtos() {}

    public record BudgetRequest(
            @NotNull Long categoryId,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
            @Pattern(regexp = "^(weekly|monthly|yearly)$") String period
    ) {}

    public record BudgetResponse(
            Long id,
            Long categoryId,
            String categoryName,
            BigDecimal limitAmount,
            String period,
            BigDecimal spentAmount,
            BigDecimal remainingAmount,
            double percentUsed,
            boolean overspent
    ) {}
}
