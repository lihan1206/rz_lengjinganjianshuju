package com.prismguard.dto.security;

import com.prismguard.entity.CheckResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityCheckResponse {
    private Long id;
    private String personName;
    private String idNumber;
    private String itemType;
    private LocalDateTime checkTime;
    private String location;
    private CheckResult result;
    private Long operatorId;
    private String operatorUsername;
    private String remarks;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

