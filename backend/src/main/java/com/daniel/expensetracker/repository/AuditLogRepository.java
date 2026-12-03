package com.daniel.expensetracker.repository;

import com.daniel.expensetracker.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog> findAllByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);
}
