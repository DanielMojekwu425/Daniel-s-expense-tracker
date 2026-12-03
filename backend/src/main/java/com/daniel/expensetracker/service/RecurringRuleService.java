package com.daniel.expensetracker.service;

import com.daniel.expensetracker.common.ApiException;
import com.daniel.expensetracker.dto.RecurringRuleDtos.RecurringRuleRequest;
import com.daniel.expensetracker.dto.RecurringRuleDtos.RecurringRuleResponse;
import com.daniel.expensetracker.entity.Account;
import com.daniel.expensetracker.entity.Category;
import com.daniel.expensetracker.entity.RecurringRule;
import com.daniel.expensetracker.entity.Transaction;
import com.daniel.expensetracker.entity.User;
import com.daniel.expensetracker.repository.AccountRepository;
import com.daniel.expensetracker.repository.CategoryRepository;
import com.daniel.expensetracker.repository.RecurringRuleRepository;
import com.daniel.expensetracker.repository.TransactionRepository;
import com.daniel.expensetracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RecurringRuleService {

    private final RecurringRuleRepository ruleRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public RecurringRuleService(
            RecurringRuleRepository ruleRepository,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository,
            UserRepository userRepository
    ) {
        this.ruleRepository = ruleRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<RecurringRuleResponse> listRules(Long userId) {
        Map<Long, Account> accounts = accountRepository.findAllByUserIdOrderByCreatedAtAscIdAsc(userId).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));
        Map<Long, Category> categories = categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));

        return ruleRepository.findAllByUserIdOrderByNextRunDateAscIdAsc(userId).stream()
                .map(r -> toResponse(r, accounts, categories))
                .toList();
    }

    @Transactional
    public RecurringRuleResponse createRule(Long userId, RecurringRuleRequest request) {
        RecurringRule rule = new RecurringRule();
        rule.setUserId(userId);
        applyAndValidate(userId, rule, request);
        RecurringRule saved = ruleRepository.save(rule);
        return listRules(userId).stream()
                .filter(r -> r.id().equals(saved.getId()))
                .findFirst()
                .orElseThrow();
    }

    @Transactional
    public void deleteRule(Long userId, Long ruleId) {
        RecurringRule rule = ruleRepository.findByIdAndUserId(ruleId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recurring rule not found"));
        ruleRepository.delete(rule);
    }

    @Transactional
    public RecurringRuleResponse triggerNow(Long userId, Long ruleId) {
        RecurringRule rule = ruleRepository.findByIdAndUserId(ruleId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Recurring rule not found"));
        executeRule(rule);
        return listRules(userId).stream()
                .filter(r -> r.id().equals(ruleId))
                .findFirst()
                .orElseThrow();
    }

    @Scheduled(cron = "0 5 * * * *")
    @Transactional
    public void processDueRules() {
        LocalDate today = LocalDate.now();
        List<RecurringRule> due = ruleRepository.findAllByActiveTrueAndNextRunDateLessThanEqual(today);
        for (RecurringRule rule : due) {
            executeRule(rule);
        }
    }

    private void executeRule(RecurringRule rule) {
        Account account = accountRepository.findById(rule.getAccountId()).orElse(null);
        User user = userRepository.findById(rule.getUserId()).orElse(null);
        if (account == null || user == null) return;

        ZoneId zone = ZoneId.of(user.getTimezone());
        OffsetDateTime occurredAt = rule.getNextRunDate().atTime(9, 0).atZone(zone).toOffsetDateTime();

        Transaction tx = new Transaction();
        tx.setUserId(rule.getUserId());
        tx.setType(rule.getType());
        tx.setAmount(rule.getAmount());
        tx.setCurrency(account.getCurrency());
        tx.setAccountId(rule.getAccountId());
        tx.setCategoryId(rule.getCategoryId());
        tx.setTitle(rule.getTitle());
        tx.setDescription("Auto-generated from recurring rule");
        tx.setOccurredAt(occurredAt);
        tx.setRecurringRuleId(rule.getId());
        transactionRepository.save(tx);

        LocalDate next = advanceDate(rule.getNextRunDate(), rule.getFrequency());
        rule.setNextRunDate(next);
        if (rule.getEndDate() != null && next.isAfter(rule.getEndDate())) {
            rule.setActive(false);
        }
        ruleRepository.save(rule);
    }

    private LocalDate advanceDate(LocalDate date, String frequency) {
        return switch (frequency) {
            case "daily" -> date.plusDays(1);
            case "weekly" -> date.plusWeeks(1);
            case "monthly" -> date.plusMonths(1);
            case "yearly" -> date.plusYears(1);
            default -> date.plusMonths(1);
        };
    }

    private void applyAndValidate(Long userId, RecurringRule rule, RecurringRuleRequest request) {
        String type = request.type().trim().toLowerCase(Locale.ROOT);
        accountRepository.findByIdAndUserId(request.accountId(), userId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Account not found"));

        if (request.categoryId() != null) {
            Category category = categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Category not found"));
            if (!category.getType().equals(type)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Category type does not match rule type");
            }
        }

        rule.setType(type);
        rule.setAmount(request.amount());
        rule.setAccountId(request.accountId());
        rule.setCategoryId(request.categoryId());
        rule.setTitle(request.title().trim());
        rule.setFrequency(request.frequency().trim().toLowerCase(Locale.ROOT));
        rule.setNextRunDate(request.nextRunDate());
        rule.setEndDate(request.endDate());
        rule.setActive(request.active() == null || request.active());
    }

    private RecurringRuleResponse toResponse(
            RecurringRule r,
            Map<Long, Account> accounts,
            Map<Long, Category> categories
    ) {
        Account account = accounts.get(r.getAccountId());
        Category category = r.getCategoryId() != null ? categories.get(r.getCategoryId()) : null;
        return new RecurringRuleResponse(
                r.getId(),
                r.getType(),
                r.getAmount(),
                r.getAccountId(),
                account != null ? account.getName() : null,
                r.getCategoryId(),
                category != null ? category.getName() : null,
                r.getTitle(),
                r.getFrequency(),
                r.getNextRunDate(),
                r.getEndDate(),
                r.isActive()
        );
    }
}
