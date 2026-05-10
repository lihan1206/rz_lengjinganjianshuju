package com.prismguard.service;

import com.prismguard.dto.dashboard.CountItem;
import com.prismguard.dto.dashboard.DailyTrendItem;
import com.prismguard.dto.dashboard.DashboardSummaryResponse;
import com.prismguard.entity.CheckResult;
import com.prismguard.entity.SecurityCheck;
import com.prismguard.repository.SecurityCheckRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final SecurityCheckRepository securityCheckRepository;

    public DashboardService(SecurityCheckRepository securityCheckRepository) {
        this.securityCheckRepository = securityCheckRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary() {
        List<SecurityCheck> all = securityCheckRepository.findAll();
        long total = all.size();
        long pass = securityCheckRepository.countByResult(CheckResult.PASS);
        long fail = securityCheckRepository.countByResult(CheckResult.FAIL);
        long warning = securityCheckRepository.countByResult(CheckResult.WARNING);
        long today = securityCheckRepository.countByCheckTimeBetween(LocalDate.now().atStartOfDay(), LocalDateTime.now());

        LocalDate startDate = LocalDate.now().minusDays(6);
        List<DailyTrendItem> dailyTrend = new ArrayList<>();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");
        for (int i = 0; i < 7; i++) {
            LocalDate day = startDate.plusDays(i);
            long count = all.stream().filter(item -> item.getCheckTime() != null && item.getCheckTime().toLocalDate().isEqual(day)).count();
            dailyTrend.add(DailyTrendItem.builder().date(day.format(formatter)).value(count).build());
        }

        List<CountItem> resultDistribution = List.of(
                CountItem.builder().label("通过").value(pass).build(),
                CountItem.builder().label("失败").value(fail).build(),
                CountItem.builder().label("警告").value(warning).build()
        );

        List<CountItem> topLocations = all.stream()
                .collect(Collectors.groupingBy(SecurityCheck::getLocation, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(entry -> CountItem.builder().label(entry.getKey()).value(entry.getValue()).build())
                .collect(Collectors.toList());

        List<CountItem> topOperators = all.stream()
                .filter(item -> item.getOperator() != null)
                .collect(Collectors.groupingBy(item -> item.getOperator().getUsername(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(entry -> CountItem.builder().label(entry.getKey()).value(entry.getValue()).build())
                .collect(Collectors.toList());

        double passRate = total == 0 ? 0 : Math.round((pass * 10000.0 / total)) / 100.0;

        return DashboardSummaryResponse.builder()
                .totalChecks(total)
                .todayChecks(today)
                .passCount(pass)
                .failCount(fail)
                .warningCount(warning)
                .passRate(passRate)
                .dailyTrend(dailyTrend)
                .resultDistribution(resultDistribution)
                .topLocations(topLocations)
                .topOperators(topOperators)
                .build();
    }
}

