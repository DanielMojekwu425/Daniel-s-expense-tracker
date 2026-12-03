package com.daniel.expensetracker.service;

import com.daniel.expensetracker.common.ApiException;
import com.daniel.expensetracker.dto.AccountDtos.AccountRequest;
import com.daniel.expensetracker.dto.AccountDtos.AccountResponse;
import com.daniel.expensetracker.entity.Account;
import com.daniel.expensetracker.entity.User;
import com.daniel.expensetracker.repository.AccountRepository;
import com.daniel.expensetracker.repository.TransactionRepository;
import com.daniel.expensetracker.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public AccountService(
            AccountRepository accountRepository,
            TransactionRepository transactionRepository,
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public List<AccountResponse> listAccounts(Long userId) {
        return accountRepository.findAllByUserIdOrderByCreatedAtAscIdAsc(userId)
                .stream()
                .map(account -> toResponse(userId, account))
                .toList();
    }

    public AccountResponse getAccount(Long userId, Long accountId) {
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));
        return toResponse(userId, account);
    }

    @Transactional
    public AccountResponse createAccount(Long userId, AccountRequest request) {
        String name = request.name().trim();
        if (accountRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this name already exists");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));

        Account account = new Account();
        account.setUserId(userId);
        account.setName(name);
        account.setType(request.type().trim().toLowerCase(Locale.ROOT));
        account.setCurrency(request.currency() != null && !request.currency().isBlank()
                ? request.currency().trim().toUpperCase(Locale.ROOT)
                : user.getBaseCurrency());
        account.setOpeningBalance(request.openingBalance());
        account.setActive(request.active() == null || request.active());

        Account saved = accountRepository.save(account);
        auditService.record(userId, "account", saved.getId(), "create", null, snapshot(saved));
        return toResponse(userId, saved);
    }

    @Transactional
    public AccountResponse updateAccount(Long userId, Long accountId, AccountRequest request) {
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Account not found"));

        String name = request.name().trim();
        if (accountRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, accountId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Another account with this name already exists");
        }

        Map<String, Object> oldValues = snapshot(account);
        account.setName(name);
        account.setType(request.type().trim().toLowerCase(Locale.ROOT));
        if (request.currency() != null && !request.currency().isBlank()) {
            account.setCurrency(request.currency().trim().toUpperCase(Locale.ROOT));
        }
        account.setOpeningBalance(request.openingBalance());
        if (request.active() != null) {
            account.setActive(request.active());
        }

        Account saved = accountRepository.save(account);
        auditService.record(userId, "account", saved.getId(), "update", oldValues, snapshot(saved));
        return toResponse(userId, saved);
    }

    private AccountResponse toResponse(Long userId, Account account) {
        BigDecimal delta = transactionRepository.computeNetDeltaForAccount(userId, account.getId());
        BigDecimal balance = account.getOpeningBalance().add(delta);
        return new AccountResponse(
                account.getId(),
                account.getName(),
                account.getType(),
                account.getCurrency(),
                account.getOpeningBalance(),
                balance,
                account.isActive(),
                account.getCreatedAt()
        );
    }

    private Map<String, Object> snapshot(Account account) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", account.getName());
        map.put("type", account.getType());
        map.put("currency", account.getCurrency());
        map.put("openingBalance", account.getOpeningBalance());
        map.put("active", account.isActive());
        return map;
    }
}
