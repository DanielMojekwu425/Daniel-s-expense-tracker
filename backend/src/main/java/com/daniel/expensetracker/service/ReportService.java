package com.daniel.expensetracker.service;

import com.daniel.expensetracker.common.ApiException;
import com.daniel.expensetracker.dto.AccountDtos.AccountResponse;
import com.daniel.expensetracker.dto.ReportDtos.*;
import com.daniel.expensetracker.entity.Category;
import com.daniel.expensetracker.entity.Transaction;
import com.daniel.expensetracker.entity.User;
import com.daniel.expensetracker.repository.CategoryRepository;
import com.daniel.expensetracker.repository.TransactionRepository;
import com.daniel.expensetracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final AccountService accountService;

    public ReportService(
            TransactionRepository transactionRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            AccountService accountService
    ) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.accountService = accountService;
    }

    @Transactional(readOnly = true)
    public OverviewResponse getOverview(Long userId) {
        User user = getUser(userId);
        ZoneId zone = resolveZone(user.getTimezone());
        ZonedDateTime now = ZonedDateTime.now(zone);

        OffsetDateTime startOfDay = now.toLocalDate().atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime startOfNextDay = now.toLocalDate().plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime startOfMonth = now.toLocalDate().withDayOfMonth(1).atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime startOfYear = now.toLocalDate().withDayOfYear(1).atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime minTime = OffsetDateTime.of(1970, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC);

        List<Transaction> allNonTransfer = transactionRepository.findNonTransferInRange(userId, minTime, startOfNextDay);

        TotalsBlock today = summarize(allNonTransfer, startOfDay, startOfNextDay);
        TotalsBlock thisMonth = summarize(allNonTransfer, startOfMonth, startOfNextDay);
        TotalsBlock thisYear = summarize(allNonTransfer, startOfYear, startOfNextDay);
        TotalsBlock allTime = summarize(allNonTransfer, minTime, startOfNextDay);

        BigDecimal totalBalance = accountService.listAccounts(userId).stream()
                .filter(AccountResponse::active)
                .map(AccountResponse::balance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new OverviewResponse(
                user.getBaseCurrency(),
                totalBalance,
                today,
                thisMonth,
                thisYear,
                allTime
        );
    }

    @Transactional(readOnly = true)
    public PeriodSummaryResponse getPeriodSummary(
            Long userId,
            String granularity,
            OffsetDateTime from,
            OffsetDateTime to,
            Long accountId
    ) {
        User user = getUser(userId);
        ZoneId zone = resolveZone(user.getTimezone());
        String normGranularity = normalizeGranularity(granularity);

        OffsetDateTime effectiveTo = to != null ? to : OffsetDateTime.now(zone).plusDays(1);
        OffsetDateTime effectiveFrom = from != null ? from : defaultFrom(normGranularity, effectiveTo, zone);

        List<Transaction> rows = transactionRepository.findNonTransferInRange(userId, effectiveFrom, effectiveTo)
                .stream()
                .filter(tx -> accountId == null || Objects.equals(tx.getAccountId(), accountId))
                .toList();

        Map<String, List<Transaction>> grouped = new TreeMap<>(Comparator.reverseOrder());
        for (Transaction tx : rows) {
            ZonedDateTime zdt = tx.getOccurredAt().atZoneSameInstant(zone);
            String key = formatBucket(zdt, normGranularity);
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(tx);
        }

        List<PeriodSummaryItem> items = grouped.entrySet().stream()
                .map(entry -> {
                    TotalsBlock block = computeBlock(entry.getValue());
                    return new PeriodSummaryItem(
                            entry.getKey(),
                            block.income(),
                            block.expense(),
                            block.net(),
                            block.count()
                    );
                })
                .toList();

        return new PeriodSummaryResponse(normGranularity, zone.getId(), items);
    }

    @Transactional(readOnly = true)
    public List<CategoryBreakdownItem> getCategoryBreakdown(
            Long userId,
            String type,
            OffsetDateTime from,
            OffsetDateTime to
    ) {
        User user = getUser(userId);
        ZoneId zone = resolveZone(user.getTimezone());
        String normType = (type == null || type.isBlank()) ? "expense" : type.trim().toLowerCase(Locale.ROOT);
        if (!"income".equals(normType) && !"expense".equals(normType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Breakdown type must be income or expense");
        }

        ZonedDateTime now = ZonedDateTime.now(zone);
        OffsetDateTime effectiveFrom = from != null ? from : now.toLocalDate().withDayOfMonth(1).atStartOfDay(zone).toOffsetDateTime();
        OffsetDateTime effectiveTo = to != null ? to : now.plusDays(1).toOffsetDateTime();

        List<Transaction> rows = transactionRepository.findNonTransferInRange(userId, effectiveFrom, effectiveTo)
                .stream()
                .filter(tx -> normType.equals(tx.getType()))
                .toList();

        Map<Long, String> categoryNames = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        Map<Long, List<Transaction>> byCategory = new LinkedHashMap<>();
        for (Transaction tx : rows) {
            Long key = tx.getCategoryId() != null ? tx.getCategoryId() : -1L;
            byCategory.computeIfAbsent(key, k -> new ArrayList<>()).add(tx);
        }

        BigDecimal grandTotal = rows.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return byCategory.entrySet().stream()
                .map(entry -> {
                    Long catId = entry.getKey() == -1L ? null : entry.getKey();
                    String catName = catId == null ? "Uncategorized" : categoryNames.getOrDefault(catId, "Unknown");
                    BigDecimal sum = entry.getValue().stream()
                            .map(Transaction::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    double pct = grandTotal.compareTo(BigDecimal.ZERO) > 0
                            ? sum.multiply(BigDecimal.valueOf(100))
                                 .divide(grandTotal, 2, RoundingMode.HALF_UP)
                                 .doubleValue()
                            : 0.0;
                    return new CategoryBreakdownItem(
                            catId,
                            catName,
                            normType,
                            sum,
                            entry.getValue().size(),
                            pct
                    );
                })
                .sorted(Comparator.comparing(CategoryBreakdownItem::totalAmount).reversed())
                .toList();
    }

    private TotalsBlock summarize(List<Transaction> rows, OffsetDateTime from, OffsetDateTime to) {
        List<Transaction> filtered = rows.stream()
                .filter(tx -> !tx.getOccurredAt().isBefore(from) && tx.getOccurredAt().isBefore(to))
                .toList();
        return computeBlock(filtered);
    }

    private TotalsBlock computeBlock(List<Transaction> rows) {
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Transaction tx : rows) {
            if ("income".equals(tx.getType())) {
                income = income.add(tx.getAmount());
            } else if ("expense".equals(tx.getType())) {
                expense = expense.add(tx.getAmount());
            }
        }
        return new TotalsBlock(income, expense, income.subtract(expense), rows.size());
    }

    private String normalizeGranularity(String raw) {
        if (raw == null || raw.isBlank()) return "day";
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "day", "daily" -> "day";
            case "month", "monthly" -> "month";
            case "year", "yearly" -> "year";
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Granularity must be day, month, or year");
        };
    }

    private OffsetDateTime defaultFrom(String granularity, OffsetDateTime to, ZoneId zone) {
        ZonedDateTime end = to.atZoneSameInstant(zone);
        return switch (granularity) {
            case "day" -> end.minusDays(30).toLocalDate().atStartOfDay(zone).toOffsetDateTime();
            case "month" -> end.minusMonths(12).toLocalDate().withDayOfMonth(1).atStartOfDay(zone).toOffsetDateTime();
            case "year" -> end.minusYears(5).toLocalDate().withDayOfYear(1).atStartOfDay(zone).toOffsetDateTime();
            default -> end.minusDays(30).toOffsetDateTime();
        };
    }

    private String formatBucket(ZonedDateTime zdt, String granularity) {
        return switch (granularity) {
            case "day" -> zdt.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE);
            case "month" -> zdt.toLocalDate().format(DateTimeFormatter.ofPattern("yyyy-MM"));
            case "year" -> String.valueOf(zdt.getYear());
            default -> zdt.toLocalDate().toString();
        };
    }

    private User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private ZoneId resolveZone(String tz) {
        try {
            return ZoneId.of(tz != null && !tz.isBlank() ? tz : "Africa/Lagos");
        } catch (Exception e) {
            return ZoneId.of("Africa/Lagos");
        }
    }
}
