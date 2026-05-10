package com.prismguard.controller;

import com.prismguard.dto.ApiResponse;
import com.prismguard.dto.config.ConfigUpdateRequest;
import com.prismguard.dto.config.SystemConfigResponse;
import com.prismguard.service.ConfigService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/configs")
public class ConfigController {

    private final ConfigService configService;

    public ConfigController(ConfigService configService) {
        this.configService = configService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<SystemConfigResponse>> list() {
        return ApiResponse.success(configService.listAll());
    }

    @PutMapping("/{key}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<SystemConfigResponse> update(@PathVariable String key, @Validated @RequestBody ConfigUpdateRequest request) {
        return ApiResponse.success("更新成功", configService.update(key, request.getConfigValue()));
    }
}

