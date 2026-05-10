package com.prismguard.service;

import com.prismguard.dto.PageResponse;
import com.prismguard.dto.audit.AuditLogQuery;
import com.prismguard.dto.audit.AuditLogResponse;
import com.prismguard.entity.AuditAction;
import com.prismguard.entity.AuditLog;
import com.prismguard.entity.UserAccount;
import com.prismguard.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(UserAccount user, AuditAction action, String target, String ipAddress) {
        AuditLog log = AuditLog.builder()
                .user(user)
                .action(action)
                .target(target)
                .ipAddress(ipAddress == null ? "未知" : ipAddress)
                .build();
        auditLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> search(AuditLogQuery query) {
        Specification<AuditLog> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.getAction() != null && !query.getAction().isBlank()) {
                predicates.add(cb.equal(root.get("action"), AuditAction.valueOf(query.getAction())));
            }
            if (query.getTarget() != null && !query.getTarget().isBlank()) {
                predicates.add(cb.like(root.get("target"), "%" + query.getTarget().trim() + "%"));
            }
            if (query.getUserId() != null) {
                predicates.add(cb.equal(root.get("user").get("id"), query.getUserId()));
            }
            if (query.getStartTime() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), query.getStartTime()));
            }
            if (query.getEndTime() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), query.getEndTime()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(Math.max(query.getPage(), 0), Math.max(query.getSize(), 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AuditLog> page = auditLogRepository.findAll(spec, pageable);
        return PageResponse.<AuditLogResponse>builder()
                .content(page.getContent().stream().map(this::toResponse).collect(Collectors.toList()))
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .build();
    }

    private AuditLogResponse toResponse(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .userId(log.getUser().getId())
                .username(log.getUser().getUsername())
                .action(log.getAction())
                .target(log.getTarget())
                .ipAddress(log.getIpAddress())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
