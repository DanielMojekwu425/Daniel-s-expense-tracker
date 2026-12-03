package com.daniel.expensetracker.repository;

import com.daniel.expensetracker.entity.Tag;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TagRepository extends JpaRepository<Tag, Long> {
    List<Tag> findAllByUserIdOrderByNameAsc(Long userId);
    Optional<Tag> findByUserIdAndNameIgnoreCase(Long userId, String name);
}
