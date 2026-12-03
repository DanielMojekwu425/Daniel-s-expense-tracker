package com.daniel.expensetracker.service;

import com.daniel.expensetracker.entity.Account;
import com.daniel.expensetracker.entity.Category;
import com.daniel.expensetracker.repository.AccountRepository;
import com.daniel.expensetracker.repository.CategoryRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class UserDefaultsSeeder {

    private final CategoryRepository categoryRepository;
    private final AccountRepository accountRepository;

    public UserDefaultsSeeder(CategoryRepository categoryRepository, AccountRepository accountRepository) {
        this.categoryRepository = categoryRepository;
        this.accountRepository = accountRepository;
    }

    public void seedForNewUser(Long userId, String baseCurrency) {
        List<String> incomeCategories = List.of(
                "Salary", "Freelance", "Business", "Investments", "Gifts & Refunds", "Other Income"
        );
        List<String> expenseCategories = List.of(
                "Food & Dining", "Transport", "Data & Airtime", "Business",
                "Rent & Housing", "Utilities", "Healthcare", "Shopping",
                "Entertainment", "Education", "Other Expense"
        );

        for (String name : incomeCategories) {
            saveCategoryIfMissing(userId, name, "income");
        }
        for (String name : expenseCategories) {
            saveCategoryIfMissing(userId, name, "expense");
        }

        saveAccountIfMissing(userId, "Cash", "cash", baseCurrency);
        saveAccountIfMissing(userId, "Bank Account", "bank", baseCurrency);
        saveAccountIfMissing(userId, "Mobile Money", "mobile_money", baseCurrency);
    }

    private void saveCategoryIfMissing(Long userId, String name, String type) {
        if (!categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, name, type)) {
            Category category = new Category();
            category.setUserId(userId);
            category.setName(name);
            category.setType(type);
            categoryRepository.save(category);
        }
    }

    private void saveAccountIfMissing(Long userId, String name, String type, String currency) {
        if (!accountRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            Account account = new Account();
            account.setUserId(userId);
            account.setName(name);
            account.setType(type);
            account.setCurrency(currency);
            account.setOpeningBalance(BigDecimal.ZERO);
            account.setActive(true);
            accountRepository.save(account);
        }
    }
}
