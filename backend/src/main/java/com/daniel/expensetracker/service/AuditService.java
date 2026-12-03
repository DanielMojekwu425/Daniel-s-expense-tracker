package com.daniel.expensetracker.service;

import com.daniel.expensetracker.dto.AuditLogResponse;
import com.daniel.expensetracker.entity.AuditLog;
import com.daniel.expensetracker.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(
            Long userId,
            String entity,
            Long entityId,
            String action,
            Map<String, Object> oldValues,
            Map<String, Object> newValues
    ) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setEntity(entity);
        log.setEntityId(entityId);
        log.setAction(action);
        log.setOldValues(oldValues);
        log.setNewValues(newValues);
        auditLogRepository.save(log);
    }

    public Page<AuditLogResponse> listForUser(Long userId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return auditLogRepository
                .findAllByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(Math.max(page, 0), safeSize))
                .map(log -> new AuditLogResponse(
                        log.getId(),
                        log.getEntity(),
                        log.getEntityId(),
                        log.getAction(),
                        log.getOldValues(),
                        log.getNewValues(),
                        log.getCreatedAt()
                ));
    }
}
