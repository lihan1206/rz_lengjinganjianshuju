package com.prismguard.controller;

import com.prismguard.dto.ApiResponse;
import com.prismguard.dto.PageResponse;
import com.prismguard.dto.common.SimpleOptionResponse;
import com.prismguard.dto.security.SecurityCheckQuery;
import com.prismguard.dto.security.SecurityCheckRequest;
import com.prismguard.dto.security.SecurityCheckResponse;
import com.prismguard.service.SecurityCheckService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/security-checks")
public class SecurityCheckController {

    private final SecurityCheckService securityCheckService;

    public SecurityCheckController(SecurityCheckService securityCheckService) {
        this.securityCheckService = securityCheckService;
    }

    @GetMapping
    public ApiResponse<PageResponse<SecurityCheckResponse>> search(SecurityCheckQuery query) {
        return ApiResponse.success(securityCheckService.search(query));
    }

    @GetMapping("/{id}")
    public ApiResponse<SecurityCheckResponse> getById(@PathVariable Long id) {
        return ApiResponse.success(securityCheckService.getById(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ApiResponse<SecurityCheckResponse> create(@Validated @RequestBody SecurityCheckRequest request, HttpServletRequest httpServletRequest) {
        return ApiResponse.success("新增成功", securityCheckService.create(request, httpServletRequest.getRemoteAddr()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ApiResponse<SecurityCheckResponse> update(@PathVariable Long id, @Validated @RequestBody SecurityCheckRequest request, HttpServletRequest httpServletRequest) {
        return ApiResponse.success("更新成功", securityCheckService.update(id, request, httpServletRequest.getRemoteAddr()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest httpServletRequest) {
        securityCheckService.delete(id, httpServletRequest.getRemoteAddr());
        return ApiResponse.success("删除成功", null);
    }

    @GetMapping("/export")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','AUDITOR')")
    public ResponseEntity<byte[]> export(SecurityCheckQuery query) {
        byte[] bytes = securityCheckService.exportExcel(query);
        String fileName = URLEncoder.encode("安检记录导出.xlsx", StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + fileName)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @GetMapping("/operators/options")
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR','AUDITOR')")
    public ApiResponse<List<SimpleOptionResponse>> operatorOptions() {
        return ApiResponse.success(securityCheckService.listAllOperatorOptions());
    }
}

