package com.prismguard.service;

import com.prismguard.dto.config.SystemConfigResponse;
import com.prismguard.entity.SystemConfig;
import com.prismguard.exception.NotFoundException;
import com.prismguard.repository.SystemConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ConfigService {

    private final SystemConfigRepository systemConfigRepository;

    public ConfigService(SystemConfigRepository systemConfigRepository) {
        this.systemConfigRepository = systemConfigRepository;
    }

    @Transactional(readOnly = true)
    public List<SystemConfigResponse> listAll() {
        return systemConfigRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public SystemConfigResponse update(String key, String value) {
        SystemConfig config = systemConfigRepository.findByConfigKey(key)
                .orElseThrow(() -> new NotFoundException("未找到配置项：" + key));
        config.setConfigValue(value);
        return toResponse(systemConfigRepository.save(config));
    }

    @Transactional(readOnly = true)
    public String getValue(String key, String defaultValue) {
        return systemConfigRepository.findByConfigKey(key).map(SystemConfig::getConfigValue).orElse(defaultValue);
    }

    private SystemConfigResponse toResponse(SystemConfig config) {
        return SystemConfigResponse.builder()
                .id(config.getId())
                .configKey(config.getConfigKey())
                .configValue(config.getConfigValue())
                .createdAt(config.getCreatedAt())
                .updatedAt(config.getUpdatedAt())
                .build();
    }
}
