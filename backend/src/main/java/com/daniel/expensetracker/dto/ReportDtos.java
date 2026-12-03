package com.daniel.expensetracker.dto;

import java.math.BigDecimal;
import java.util.List;

public final class ReportDtos {
    private ReportDtos() {}

    public record TotalsBlock(
            BigDecimal income,
            BigDecimal expense,
            BigDecimal net,
            long count
    ) {}

    public record OverviewResponse(
            String currency,
            BigDecimal totalBalance,
            TotalsBlock today,
            TotalsBlock thisMonth,
            TotalsBlock thisYear,
            TotalsBlock allTime
    ) {}

    public record PeriodSummaryItem(
            String period,
            BigDecimal totalIncome,
            BigDecimal totalExpense,
            BigDecimal net,
            long transactionCount
    ) {}

    public record CategoryBreakdownItem(
            Long categoryId,
            String categoryName,
            String type,
            BigDecimal totalAmount,
            long transactionCount,
            double percentage
    ) {}

    public record PeriodSummaryResponse(
            String granularity,
            String timezone,
            List<PeriodSummaryItem> items
    ) {}
}
