package com.daniel.expensetracker.repository;

import com.daniel.expensetracker.entity.RecurringRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RecurringRuleRepository extends JpaRepository<RecurringRule, Long> {
    List<RecurringRule> findAllByUserIdOrderByNextRunDateAscIdAsc(Long userId);
    Optional<RecurringRule> findByIdAndUserId(Long id, Long userId);
    List<RecurringRule> findAllByActiveTrueAndNextRunDateLessThanEqual(LocalDate date);
}
