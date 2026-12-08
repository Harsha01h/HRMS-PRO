package com.hrmspro.modules.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record LeaveSummaryDashboardResponse(
    LocalDate startDate,
    LocalDate endDate,
    long pendingCount,
    long approvedCount,
    long rejectedCount,
    long cancelledCount,
    List<TypeBreakdown> byType
) {
    public record TypeBreakdown(
        String leaveTypeCode,
        String leaveTypeName,
        long requestCount,
        BigDecimal totalDays
    ) {}
}
