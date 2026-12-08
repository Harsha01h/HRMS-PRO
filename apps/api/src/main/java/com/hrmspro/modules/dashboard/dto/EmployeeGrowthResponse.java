package com.hrmspro.modules.dashboard.dto;

import java.util.List;

public record EmployeeGrowthResponse(
    long totalEmployees,
    List<MonthlyGrowthPoint> points
) {
    public record MonthlyGrowthPoint(
        String month,
        long newJoiners,
        long cumulativeEmployees
    ) {}
}
