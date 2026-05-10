package com.prismguard.dto.security;

import com.prismguard.entity.CheckResult;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Getter
@Setter
public class SecurityCheckRequest {
    @NotBlank(message = "不能为空")
    private String personName;

    private String idNumber;

    @NotBlank(message = "不能为空")
    private String itemType;

    @NotNull(message = "不能为空")
    private LocalDateTime checkTime;

    @NotBlank(message = "不能为空")
    private String location;

    @NotNull(message = "不能为空")
    private CheckResult result;

    @NotNull(message = "不能为空")
    private Long operatorId;

    private String remarks;
}

