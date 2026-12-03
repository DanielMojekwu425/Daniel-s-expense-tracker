package com.daniel.expensetracker.service;

import com.daniel.expensetracker.common.ApiException;
import com.daniel.expensetracker.dto.TransactionDtos.TransactionPageResponse;
import com.daniel.expensetracker.dto.TransactionDtos.TransactionRequest;
import com.daniel.expensetracker.dto.TransactionDtos.TransactionResponse;
import com.daniel.expensetracker.entity.Account;
import com.daniel.expensetracker.entity.Category;
import com.daniel.expensetracker.entity.Tag;
import com.daniel.expensetracker.entity.Transaction;
import com.daniel.expensetracker.repository.AccountRepository;
import com.daniel.expensetracker.repository.CategoryRepository;
import com.daniel.expensetracker.repository.TagRepository;
import com.daniel.expensetracker.repository.TransactionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final AuditService auditService;

    public TransactionService(
            TransactionRepository transactionRepository,
            AccountRepository accountRepository,
            CategoryRepository categoryRepository,
            TagRepository tagRepository,
            AuditService auditService
    ) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public TransactionPageResponse listTransactions(
            Long userId,
            String type,
            Long accountId,
            Long categoryId,
            OffsetDateTime from,
            OffsetDateTime to,
            String query,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Specification<Transaction> spec = buildSpec(userId, type, accountId, categoryId, from, to, query);
        PageRequest pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))
        );

        Page<Transaction> result = transactionRepository.findAll(spec, pageable);
        Map<Long, Account> accounts = loadAccountMap(userId);
        Map<Long, Category> categories = loadCategoryMap(userId);

        List<TransactionResponse> items = result.getContent().stream()
                .map(tx -> toResponse(tx, accounts, categories))
                .toList();

        return new TransactionPageResponse(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(Long userId, Long transactionId) {
        Transaction tx = transactionRepository.findByIdAndUserIdAndDeletedAtIsNull(transactionId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transaction not found"));
        return toResponse(tx, loadAccountMap(userId), loadCategoryMap(userId));
    }

    @Transactional
    public TransactionResponse createTransaction(Long userId, TransactionRequest request) {
        Transaction tx = new Transaction();
        tx.setUserId(userId);
        applyAndValidate(userId, tx, request);

        Transaction saved = transactionRepository.save(tx);
        auditService.record(userId, "transaction", saved.getId(), "create", null, snapshot(saved));
        return toResponse(saved, loadAccountMap(userId), loadCategoryMap(userId));
    }

    @Transactional
    public TransactionResponse updateTransaction(Long userId, Long transactionId, TransactionRequest request) {
        Transaction tx = transactionRepository.findByIdAndUserIdAndDeletedAtIsNull(transactionId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transaction not found"));

        Map<String, Object> oldValues = snapshot(tx);
        applyAndValidate(userId, tx, request);

        Transaction saved = transactionRepository.save(tx);
        auditService.record(userId, "transaction", saved.getId(), "update", oldValues, snapshot(saved));
        return toResponse(saved, loadAccountMap(userId), loadCategoryMap(userId));
    }

    @Transactional
    public void deleteTransaction(Long userId, Long transactionId) {
        Transaction tx = transactionRepository.findByIdAndUserIdAndDeletedAtIsNull(transactionId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transaction not found"));

        Map<String, Object> oldValues = snapshot(tx);
        tx.setDeletedAt(OffsetDateTime.now());
        transactionRepository.save(tx);
        auditService.record(userId, "transaction", tx.getId(), "delete", oldValues, null);
    }

    @Transactional(readOnly = true)
    public String exportCsv(
            Long userId,
            String type,
            Long accountId,
            Long categoryId,
            OffsetDateTime from,
            OffsetDateTime to,
            String query
    ) {
        Specification<Transaction> spec = buildSpec(userId, type, accountId, categoryId, from, to, query);
        List<Transaction> rows = transactionRepository.findAll(
                spec,
                Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"))
        );
        Map<Long, Account> accounts = loadAccountMap(userId);
        Map<Long, Category> categories = loadCategoryMap(userId);

        StringBuilder sb = new StringBuilder();
        sb.append("ID,Occurred At,Type,Title,Amount,Currency,Account,To Account,Category,Counterparty,Payment Ref,Description,Tags\n");
        for (Transaction tx : rows) {
            TransactionResponse r = toResponse(tx, accounts, categories);
            sb.append(r.id()).append(',')
              .append(csvEscape(r.occurredAt().toString())).append(',')
              .append(csvEscape(r.type())).append(',')
              .append(csvEscape(r.title())).append(',')
              .append(r.amount().toPlainString()).append(',')
              .append(csvEscape(r.currency())).append(',')
              .append(csvEscape(r.accountName())).append(',')
              .append(csvEscape(r.toAccountName())).append(',')
              .append(csvEscape(r.categoryName())).append(',')
              .append(csvEscape(r.counterparty())).append(',')
              .append(csvEscape(r.paymentRef())).append(',')
              .append(csvEscape(r.description())).append(',')
              .append(csvEscape(String.join("; ", r.tags())))
              .append('\n');
        }
        return sb.toString();
    }

    private void applyAndValidate(Long userId, Transaction tx, TransactionRequest request) {
        String type = request.type().trim().toLowerCase(Locale.ROOT);
        Account sourceAccount = accountRepository.findByIdAndUserId(request.accountId(), userId)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Account not found"));

        if ("transfer".equals(type)) {
            if (request.toAccountId() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Destination account is required for transfers");
            }
            if (request.toAccountId().equals(request.accountId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Destination account must differ from source account");
            }
            accountRepository.findByIdAndUserId(request.toAccountId(), userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Destination account not found"));
            tx.setToAccountId(request.toAccountId());
            tx.setCategoryId(null);
        } else {
            if (request.toAccountId() != null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "toAccountId is only allowed for transfers");
            }
            tx.setToAccountId(null);
            if (request.categoryId() != null) {
                Category category = categoryRepository.findByIdAndUserId(request.categoryId(), userId)
                        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Category not found"));
                if (!category.getType().equals(type)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST,
                            "Category type (" + category.getType() + ") does not match transaction type (" + type + ")");
                }
                tx.setCategoryId(category.getId());
            } else {
                tx.setCategoryId(null);
            }
        }

        String currency = (request.currency() != null && !request.currency().isBlank())
                ? request.currency().trim().toUpperCase(Locale.ROOT)
                : sourceAccount.getCurrency();

        tx.setType(type);
        tx.setAmount(request.amount());
        tx.setCurrency(currency);
        tx.setAccountId(sourceAccount.getId());
        tx.setTitle(request.title().trim());
        tx.setDescription(trimToNull(request.description()));
        tx.setCounterparty(trimToNull(request.counterparty()));
        tx.setPaymentRef(trimToNull(request.paymentRef()));
        tx.setOccurredAt(request.occurredAt());
        tx.setTags(resolveTags(userId, request.tags()));
    }

    private Set<Tag> resolveTags(Long userId, List<String> tagNames) {
        if (tagNames == null || tagNames.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<Tag> resolved = new LinkedHashSet<>();
        for (String raw : tagNames) {
            if (raw == null || raw.isBlank()) continue;
            String normalized = raw.trim();
            if (normalized.length() > 50) {
                normalized = normalized.substring(0, 50);
            }
            String finalName = normalized;
            Tag tag = tagRepository.findByUserIdAndNameIgnoreCase(userId, finalName)
                    .orElseGet(() -> {
                        Tag created = new Tag();
                        created.setUserId(userId);
                        created.setName(finalName);
                        return tagRepository.save(created);
                    });
            resolved.add(tag);
        }
        return resolved;
    }

    private Specification<Transaction> buildSpec(
            Long userId,
            String type,
            Long accountId,
            Long categoryId,
            OffsetDateTime from,
            OffsetDateTime to,
            String query
    ) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            predicates.add(cb.isNull(root.get("deletedAt")));

            if (type != null && !type.isBlank()) {
                predicates.add(cb.equal(root.get("type"), type.trim().toLowerCase(Locale.ROOT)));
            }
            if (accountId != null) {
                predicates.add(cb.or(
                        cb.equal(root.get("accountId"), accountId),
                        cb.equal(root.get("toAccountId"), accountId)
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                List<Predicate> searchPredicates = new ArrayList<>();
                searchPredicates.add(cb.like(cb.lower(root.get("title")), pattern));
                searchPredicates.add(cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern));
                searchPredicates.add(cb.like(cb.lower(cb.coalesce(root.get("counterparty"), "")), pattern));
                searchPredicates.add(cb.like(cb.lower(cb.coalesce(root.get("paymentRef"), "")), pattern));
                try {
                    BigDecimal numeric = new BigDecimal(query.trim().replace(",", ""));
                    searchPredicates.add(cb.equal(root.get("amount"), numeric));
                } catch (NumberFormatException ignored) {
                }
                predicates.add(cb.or(searchPredicates.toArray(Predicate[]::new)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Map<Long, Account> loadAccountMap(Long userId) {
        return accountRepository.findAllByUserIdOrderByCreatedAtAscIdAsc(userId).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));
    }

    private Map<Long, Category> loadCategoryMap(Long userId) {
        return categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId).stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));
    }

    private TransactionResponse toResponse(
            Transaction tx,
            Map<Long, Account> accounts,
            Map<Long, Category> categories
    ) {
        Account account = accounts.get(tx.getAccountId());
        Account toAccount = tx.getToAccountId() != null ? accounts.get(tx.getToAccountId()) : null;
        Category category = tx.getCategoryId() != null ? categories.get(tx.getCategoryId()) : null;
        List<String> tags = tx.getTags().stream().map(Tag::getName).sorted().toList();

        return new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmount(),
                tx.getCurrency(),
                tx.getAccountId(),
                account != null ? account.getName() : null,
                tx.getToAccountId(),
                toAccount != null ? toAccount.getName() : null,
                tx.getCategoryId(),
                category != null ? category.getName() : null,
                tx.getTitle(),
                tx.getDescription(),
                tx.getCounterparty(),
                tx.getPaymentRef(),
                tx.getOccurredAt(),
                tx.getRecurringRuleId(),
                tags,
                tx.getCreatedAt(),
                tx.getUpdatedAt()
        );
    }

    private Map<String, Object> snapshot(Transaction tx) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", tx.getType());
        map.put("amount", tx.getAmount());
        map.put("currency", tx.getCurrency());
        map.put("accountId", tx.getAccountId());
        map.put("toAccountId", tx.getToAccountId());
        map.put("categoryId", tx.getCategoryId());
        map.put("title", tx.getTitle());
        map.put("description", tx.getDescription());
        map.put("counterparty", tx.getCounterparty());
        map.put("paymentRef", tx.getPaymentRef());
        map.put("occurredAt", tx.getOccurredAt() != null ? tx.getOccurredAt().toString() : null);
        return map;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String csvEscape(String value) {
        if (value == null) return "";
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }
}
