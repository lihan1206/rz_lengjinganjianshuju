package com.prismguard.repository;

import com.prismguard.entity.CheckResult;
import com.prismguard.entity.SecurityCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.List;

public interface SecurityCheckRepository extends JpaRepository<SecurityCheck, Long>, JpaSpecificationExecutor<SecurityCheck> {
    long countByResult(CheckResult result);

    long countByCheckTimeBetween(LocalDateTime start, LocalDateTime end);

    List<SecurityCheck> findByCheckTimeBetweenOrderByCheckTimeAsc(LocalDateTime start, LocalDateTime end);
}

