package com.daniel.expensetracker.dto;

import java.time.OffsetDateTime;
import java.util.Map;

public record AuditLogResponse(
        Long id,
        String entity,
        Long entityId,
        String action,
        Map<String, Object> oldValues,
        Map<String, Object> newValues,
        OffsetDateTime createdAt
) {}
