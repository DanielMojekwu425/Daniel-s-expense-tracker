package com.daniel.expensetracker.controller;

import com.daniel.expensetracker.common.SecurityUtils;
import com.daniel.expensetracker.dto.RecurringRuleDtos.RecurringRuleRequest;
import com.daniel.expensetracker.dto.RecurringRuleDtos.RecurringRuleResponse;
import com.daniel.expensetracker.service.RecurringRuleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recurring-rules")
public class RecurringRuleController {

    private final RecurringRuleService recurringRuleService;

    public RecurringRuleController(RecurringRuleService recurringRuleService) {
        this.recurringRuleService = recurringRuleService;
    }

    @GetMapping
    public List<RecurringRuleResponse> list() {
        return recurringRuleService.listRules(SecurityUtils.currentUserId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecurringRuleResponse create(@Valid @RequestBody RecurringRuleRequest request) {
        return recurringRuleService.createRule(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/{id}/run")
    public RecurringRuleResponse runNow(@PathVariable Long id) {
        return recurringRuleService.triggerNow(SecurityUtils.currentUserId(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        recurringRuleService.deleteRule(SecurityUtils.currentUserId(), id);
    }
}
