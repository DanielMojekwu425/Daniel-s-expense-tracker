package com.daniel.expensetracker.service;

import com.daniel.expensetracker.common.ApiException;
import com.daniel.expensetracker.dto.CategoryDtos.CategoryRequest;
import com.daniel.expensetracker.dto.CategoryDtos.CategoryResponse;
import com.daniel.expensetracker.entity.Category;
import com.daniel.expensetracker.repository.CategoryRepository;
import com.daniel.expensetracker.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;

    public CategoryService(CategoryRepository categoryRepository, TransactionRepository transactionRepository) {
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
    }

    public List<CategoryResponse> listCategories(Long userId, String type) {
        List<Category> categories = (type != null && !type.isBlank())
                ? categoryRepository.findAllByUserIdAndTypeOrderByNameAsc(userId, type.trim().toLowerCase(Locale.ROOT))
                : categoryRepository.findAllByUserIdOrderByTypeAscNameAsc(userId);
        return categories.stream().map(this::toResponse).toList();
    }

    @Transactional
    public CategoryResponse createCategory(Long userId, CategoryRequest request) {
        String name = request.name().trim();
        String type = request.type().trim().toLowerCase(Locale.ROOT);
        if (categoryRepository.existsByUserIdAndNameIgnoreCaseAndType(userId, name, type)) {
            throw new ApiException(HttpStatus.CONFLICT, "Category already exists for type " + type);
        }

        if (request.parentId() != null) {
            Category parent = categoryRepository.findByIdAndUserId(request.parentId(), userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Parent category not found"));
            if (!parent.getType().equals(type)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Parent category type must match");
            }
        }

        Category category = new Category();
        category.setUserId(userId);
        category.setName(name);
        category.setType(type);
        category.setParentId(request.parentId());
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long userId, Long categoryId) {
        Category category = categoryRepository.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"));
        if (transactionRepository.existsByUserIdAndCategoryIdAndDeletedAtIsNull(userId, categoryId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot delete category that is used by transactions");
        }
        categoryRepository.delete(category);
    }

    private CategoryResponse toResponse(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getType(), c.getParentId());
    }
}
