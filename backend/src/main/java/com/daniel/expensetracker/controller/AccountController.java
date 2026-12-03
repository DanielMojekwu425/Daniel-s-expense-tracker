package com.daniel.expensetracker.controller;

import com.daniel.expensetracker.common.SecurityUtils;
import com.daniel.expensetracker.dto.AccountDtos.AccountRequest;
import com.daniel.expensetracker.dto.AccountDtos.AccountResponse;
import com.daniel.expensetracker.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountResponse> list() {
        return accountService.listAccounts(SecurityUtils.currentUserId());
    }

    @GetMapping("/{id}")
    public AccountResponse get(@PathVariable Long id) {
        return accountService.getAccount(SecurityUtils.currentUserId(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@Valid @RequestBody AccountRequest request) {
        return accountService.createAccount(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/{id}")
    public AccountResponse update(@PathVariable Long id, @Valid @RequestBody AccountRequest request) {
        return accountService.updateAccount(SecurityUtils.currentUserId(), id, request);
    }
}
