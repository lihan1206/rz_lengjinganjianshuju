package com.prismguard.dto.config;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;

@Getter
@Setter
public class ConfigUpdateRequest {
    @NotBlank(message = "不能为空")
    private String configValue;
}

