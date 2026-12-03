package com.daniel.expensetracker.service;

import com.daniel.expensetracker.common.ApiException;
import com.daniel.expensetracker.dto.BudgetDtos.BudgetRequest;
import com.daniel.expensetracker.dto.BudgetDtos.BudgetResponse;
import com.daniel.expensetracker.entity.Budget;
import com.daniel.expensetracker.entity.Category;
import com.daniel.expensetracker.entity.Transaction;
import com.daniel.expensetracker.entity.User;
import com.daniel.expensetracker.repository.BudgetRepository;
import com.daniel.expensetracker.repository.CategoryRepository;
import com.daniel.expensetracker.repository.TransactionRepository;
import com.daniel.expensetracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository,
            UserRepository userRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> listBudgets(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        ZoneId zone = ZoneId.of(user.getTimezone());

        Map<Long, String> categoryNames = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId)
                .stream()
                .collect(Collectors.toMap(Category::getId, Category::getName));

        return budgetRepository.findAllByUserIdOrderByIdAsc(userId).stream()
                .map(b -> toResponse(userId, b, categoryNames.getOrDefault(b.getCategoryId(), "Unknown"), zone))
                .toList();
    }

    @Transactional
    public BudgetResponse upsertBudget(Long userId, BudgetRequest request) {
        Category category = categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Category not found"));
        if (!"expense".equals(category.getType())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Budgets can only be set for expense categories");
        }

        String period = (request.period() == null || request.period().isBlank())
                ? "monthly"
                : request.period().trim().toLowerCase(Locale.ROOT);

        Budget budget = budgetRepository.findByUserIdAndCategoryIdAndPeriod(userId, category.getId(), period)
                .orElseGet(() -> {
                    Budget created = new Budget();
                    created.setUserId(userId);
                    created.setCategoryId(category.getId());
                    created.setPeriod(period);
                    return created;
                });
        budget.setAmount(request.amount());

        Budget saved = budgetRepository.save(budget);
        User user = userRepository.findById(userId).orElseThrow();
        return toResponse(userId, saved, category.getName(), ZoneId.of(user.getTimezone()));
    }

    @Transactional
    public void deleteBudget(Long userId, Long budgetId) {
        Budget budget = budgetRepository.findByIdAndUserId(budgetId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Budget not found"));
        budgetRepository.delete(budget);
    }

    private BudgetResponse toResponse(Long userId, Budget budget, String categoryName, ZoneId zone) {
        ZonedDateTime now = ZonedDateTime.now(zone);
        OffsetDateTime from = switch (budget.getPeriod()) {
            case "weekly" -> now.toLocalDate().with(DayOfWeek.MONDAY).atStartOfDay(zone).toOffsetDateTime();
            case "yearly" -> now.toLocalDate().withDayOfYear(1).atStartOfDay(zone).toOffsetDateTime();
            default -> now.toLocalDate().withDayOfMonth(1).atStartOfDay(zone).toOffsetDateTime();
        };
        OffsetDateTime to = now.plusDays(1).toOffsetDateTime();

        BigDecimal spent = transactionRepository.findNonTransferInRange(userId, from, to).stream()
                .filter(tx -> "expense".equals(tx.getType()) && budget.getCategoryId().equals(tx.getCategoryId()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = budget.getAmount().subtract(spent);
        double percentUsed = budget.getAmount().compareTo(BigDecimal.ZERO) > 0
                ? spent.multiply(BigDecimal.valueOf(100))
                       .divide(budget.getAmount(), 2, RoundingMode.HALF_UP)
                       .doubleValue()
                : 0.0;

        return new BudgetResponse(
                budget.getId(),
                budget.getCategoryId(),
                categoryName,
                budget.getAmount(),
                budget.getPeriod(),
                spent,
                remaining,
                percentUsed,
                spent.compareTo(budget.getAmount()) > 0
        );
    }
}
