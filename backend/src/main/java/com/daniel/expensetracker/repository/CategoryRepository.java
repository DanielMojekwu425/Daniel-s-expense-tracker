package com.daniel.expensetracker.repository;

import com.daniel.expensetracker.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByUserIdOrderByTypeAscNameAsc(Long userId);
    List<Category> findAllByUserIdAndTypeOrderByNameAsc(Long userId, String type);
    Optional<Category> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndNameIgnoreCaseAndType(Long userId, String name, String type);
}
