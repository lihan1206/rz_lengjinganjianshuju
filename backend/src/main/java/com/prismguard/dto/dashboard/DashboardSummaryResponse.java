package com.prismguard.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardSummaryResponse {
    private long totalChecks;
    private long todayChecks;
    private long passCount;
    private long failCount;
    private long warningCount;
    private double passRate;
    private List<DailyTrendItem> dailyTrend;
    private List<CountItem> resultDistribution;
    private List<CountItem> topLocations;
    private List<CountItem> topOperators;
}

