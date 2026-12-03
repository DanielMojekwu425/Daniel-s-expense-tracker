package com.daniel.expensetracker.controller;

import com.daniel.expensetracker.common.SecurityUtils;
import com.daniel.expensetracker.dto.BudgetDtos.BudgetRequest;
import com.daniel.expensetracker.dto.BudgetDtos.BudgetResponse;
import com.daniel.expensetracker.service.BudgetService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {

    private final BudgetService budgetService;

    public BudgetController(BudgetService budgetService) {
        this.budgetService = budgetService;
    }

    @GetMapping
    public List<BudgetResponse> list() {
        return budgetService.listBudgets(SecurityUtils.currentUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BudgetResponse upsert(@Valid @RequestBody BudgetRequest request) {
        return budgetService.upsertBudget(SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        budgetService.deleteBudget(SecurityUtils.currentUserId(), id);
    }
}
