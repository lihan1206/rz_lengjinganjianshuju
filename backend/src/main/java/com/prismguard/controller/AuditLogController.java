package com.prismguard.controller;

import com.prismguard.dto.ApiResponse;
import com.prismguard.dto.PageResponse;
import com.prismguard.dto.audit.AuditLogQuery;
import com.prismguard.dto.audit.AuditLogResponse;
import com.prismguard.service.AuditLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public ApiResponse<PageResponse<AuditLogResponse>> search(AuditLogQuery query) {
        return ApiResponse.success(auditLogService.search(query));
    }
}

