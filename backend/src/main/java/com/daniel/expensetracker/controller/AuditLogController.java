package com.daniel.expensetracker.controller;

import com.daniel.expensetracker.dto.AuditLogResponse;
import com.daniel.expensetracker.service.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.daniel.expensetracker.common.SecurityUtils.currentUserId;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditService auditService;

    public AuditLogController(AuditService auditService) {
        this.auditService = auditService;
    }

    public record AuditLogPageResponse(
            List<AuditLogResponse> content,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {}

    @GetMapping
    public AuditLogPageResponse list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        Page<AuditLogResponse> result = auditService.listForUser(currentUserId(), page, size);
        return new AuditLogPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }
}
