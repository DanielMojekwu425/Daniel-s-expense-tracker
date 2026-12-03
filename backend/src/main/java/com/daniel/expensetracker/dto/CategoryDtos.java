package com.daniel.expensetracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class CategoryDtos {
    private CategoryDtos() {}

    public record CategoryRequest(
            @NotBlank @Size(max = 80) String name,
            @NotBlank @Pattern(regexp = "^(income|expense)$", message = "Category type must be income or expense") String type,
            Long parentId
    ) {}

    public record CategoryResponse(
            Long id,
            String name,
            String type,
            Long parentId
    ) {}
}
