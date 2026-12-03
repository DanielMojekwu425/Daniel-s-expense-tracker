package com.daniel.expensetracker.repository;

import com.daniel.expensetracker.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);

    boolean existsByUserIdAndCategoryIdAndDeletedAtIsNull(Long userId, Long categoryId);

    @Query("""
            SELECT COALESCE(SUM(
              CASE
                WHEN t.type = 'income'   AND t.accountId = :accountId   THEN t.amount
                WHEN t.type = 'expense'  AND t.accountId = :accountId   THEN -t.amount
                WHEN t.type = 'transfer' AND t.accountId = :accountId   THEN -t.amount
                WHEN t.type = 'transfer' AND t.toAccountId = :accountId THEN t.amount
                ELSE 0
              END
            ), 0)
            FROM Transaction t
            WHERE t.userId = :userId AND t.deletedAt IS NULL
              AND (t.accountId = :accountId OR t.toAccountId = :accountId)
            """)
    BigDecimal computeNetDeltaForAccount(@Param("userId") Long userId, @Param("accountId") Long accountId);

    @Query("""
            SELECT t FROM Transaction t
            WHERE t.userId = :userId
              AND t.deletedAt IS NULL
              AND t.type <> 'transfer'
              AND t.occurredAt >= :from
              AND t.occurredAt < :to
            """)
    List<Transaction> findNonTransferInRange(
            @Param("userId") Long userId,
            @Param("from") OffsetDateTime from,
            @Param("to") OffsetDateTime to
    );
}
