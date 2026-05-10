package com.prismguard.service;

import com.prismguard.dto.PageResponse;
import com.prismguard.dto.common.SimpleOptionResponse;
import com.prismguard.dto.security.SecurityCheckQuery;
import com.prismguard.dto.security.SecurityCheckRequest;
import com.prismguard.dto.security.SecurityCheckResponse;
import com.prismguard.entity.AuditAction;
import com.prismguard.entity.CheckResult;
import com.prismguard.entity.SecurityCheck;
import com.prismguard.entity.UserAccount;
import com.prismguard.exception.NotFoundException;
import com.prismguard.repository.SecurityCheckRepository;
import com.prismguard.repository.UserRepository;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.criteria.Predicate;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class SecurityCheckService {

    private final SecurityCheckRepository securityCheckRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final AuditLogService auditLogService;

    public SecurityCheckService(SecurityCheckRepository securityCheckRepository,
                                UserRepository userRepository,
                                CurrentUserService currentUserService,
                                AuditLogService auditLogService) {
        this.securityCheckRepository = securityCheckRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PageResponse<SecurityCheckResponse> search(SecurityCheckQuery query) {
        Specification<SecurityCheck> spec = buildSpecification(query);
        Pageable pageable = PageRequest.of(Math.max(query.getPage(), 0), Math.max(query.getSize(), 1),
                Sort.by(Sort.Direction.DESC, "checkTime").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<SecurityCheck> page = securityCheckRepository.findAll(spec, pageable);
        return PageResponse.<SecurityCheckResponse>builder()
                .content(page.getContent().stream().map(this::toResponse).collect(Collectors.toList()))
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .build();
    }

    @Transactional(readOnly = true)
    public SecurityCheckResponse getById(Long id) {
        return toResponse(requireEntity(id));
    }

    @Transactional
    public SecurityCheckResponse create(SecurityCheckRequest request, String ipAddress) {
        UserAccount operator = userRepository.findById(request.getOperatorId())
                .orElseThrow(() -> new NotFoundException("未找到操作员"));
        SecurityCheck entity = SecurityCheck.builder()
                .personName(request.getPersonName())
                .idNumber(request.getIdNumber())
                .itemType(request.getItemType())
                .checkTime(request.getCheckTime())
                .location(request.getLocation())
                .result(request.getResult())
                .operator(operator)
                .remarks(request.getRemarks())
                .build();
        SecurityCheck saved = securityCheckRepository.save(entity);
        auditLogService.record(currentUserService.requireCurrentUser(), AuditAction.CREATE, "security_check:" + saved.getId(), ipAddress);
        return toResponse(saved);
    }

    @Transactional
    public SecurityCheckResponse update(Long id, SecurityCheckRequest request, String ipAddress) {
        SecurityCheck entity = requireEntity(id);
        UserAccount operator = userRepository.findById(request.getOperatorId())
                .orElseThrow(() -> new NotFoundException("未找到操作员"));
        entity.setPersonName(request.getPersonName());
        entity.setIdNumber(request.getIdNumber());
        entity.setItemType(request.getItemType());
        entity.setCheckTime(request.getCheckTime());
        entity.setLocation(request.getLocation());
        entity.setResult(request.getResult());
        entity.setOperator(operator);
        entity.setRemarks(request.getRemarks());
        SecurityCheck saved = securityCheckRepository.save(entity);
        auditLogService.record(currentUserService.requireCurrentUser(), AuditAction.UPDATE, "security_check:" + saved.getId(), ipAddress);
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id, String ipAddress) {
        SecurityCheck entity = requireEntity(id);
        securityCheckRepository.delete(entity);
        auditLogService.record(currentUserService.requireCurrentUser(), AuditAction.DELETE, "security_check:" + id, ipAddress);
    }

    @Transactional(readOnly = true)
    public byte[] exportExcel(SecurityCheckQuery query) {
        Specification<SecurityCheck> spec = buildSpecification(query);
        List<SecurityCheck> data = securityCheckRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "checkTime"));
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("安检记录");
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            String[] headers = {"ID", "人员姓名", "身份证号", "物品类型", "检查时间", "检查地点", "结果", "操作员", "备注", "创建时间"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (int i = 0; i < data.size(); i++) {
                SecurityCheck item = data.get(i);
                Row row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(item.getId());
                row.createCell(1).setCellValue(nvl(item.getPersonName()));
                row.createCell(2).setCellValue(nvl(item.getIdNumber()));
                row.createCell(3).setCellValue(nvl(item.getItemType()));
                row.createCell(4).setCellValue(item.getCheckTime() == null ? "" : formatter.format(item.getCheckTime()));
                row.createCell(5).setCellValue(nvl(item.getLocation()));
                row.createCell(6).setCellValue(item.getResult() == null ? "" : item.getResult().name());
                row.createCell(7).setCellValue(item.getOperator() == null ? "" : item.getOperator().getUsername());
                row.createCell(8).setCellValue(nvl(item.getRemarks()));
                row.createCell(9).setCellValue(item.getCreatedAt() == null ? "" : formatter.format(item.getCreatedAt()));
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException ex) {
            throw new RuntimeException("导出 Excel 失败", ex);
        }
    }

    @Transactional(readOnly = true)
    public List<SimpleOptionResponse> listAllOperatorOptions() {
        return userRepository.findByRoleIn(List.of(com.prismguard.entity.Role.ADMIN, com.prismguard.entity.Role.OPERATOR))
                .stream()
                .sorted(Comparator.comparing(UserAccount::getId))
                .map(user -> SimpleOptionResponse.builder()
                        .value(String.valueOf(user.getId()))
                        .label(user.getUsername() + "（" + user.getRole().name() + "）")
                        .build())
                .collect(Collectors.toList());
    }

    private SecurityCheck requireEntity(Long id) {
        return securityCheckRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("未找到对应的安检记录"));
    }

    private Specification<SecurityCheck> buildSpecification(SecurityCheckQuery query) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query.getPersonName() != null && !query.getPersonName().isBlank()) {
                predicates.add(cb.like(root.get("personName"), "%" + query.getPersonName().trim() + "%"));
            }
            if (query.getLocation() != null && !query.getLocation().isBlank()) {
                predicates.add(cb.like(root.get("location"), "%" + query.getLocation().trim() + "%"));
            }
            if (query.getItemType() != null && !query.getItemType().isBlank()) {
                predicates.add(cb.like(root.get("itemType"), "%" + query.getItemType().trim() + "%"));
            }
            if (query.getResult() != null) {
                predicates.add(cb.equal(root.get("result"), query.getResult()));
            }
            if (query.getOperatorId() != null) {
                predicates.add(cb.equal(root.get("operator").get("id"), query.getOperatorId()));
            }
            if (query.getStartTime() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("checkTime"), query.getStartTime()));
            }
            if (query.getEndTime() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("checkTime"), query.getEndTime()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private SecurityCheckResponse toResponse(SecurityCheck item) {
        return SecurityCheckResponse.builder()
                .id(item.getId())
                .personName(item.getPersonName())
                .idNumber(item.getIdNumber())
                .itemType(item.getItemType())
                .checkTime(item.getCheckTime())
                .location(item.getLocation())
                .result(item.getResult())
                .operatorId(item.getOperator() == null ? null : item.getOperator().getId())
                .operatorUsername(item.getOperator() == null ? null : item.getOperator().getUsername())
                .remarks(item.getRemarks())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }

    private String nvl(String value) {
        return value == null ? "" : value;
    }
}

