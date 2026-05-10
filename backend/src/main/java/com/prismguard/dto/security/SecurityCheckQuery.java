package com.prismguard.dto.security;

import com.prismguard.entity.CheckResult;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter
@Setter
public class SecurityCheckQuery {
    private String personName;
    private String location;
    private String itemType;
    private CheckResult result;
    private Long operatorId;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime startTime;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
    private Integer page = 0;
    private Integer size = 10;
}

