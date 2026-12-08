package com.hrmspro.modules.dashboard.dto;

import java.time.LocalDate;
import java.util.List;

public record AttendanceTrendsResponse(
    LocalDate startDate,
    LocalDate endDate,
    long totalPresent,
    long totalLate,
    long totalHalfDay,
    long totalAbsent,
    long totalOnLeave,
    double averageWorkingHours,
    double attendancePercentage,
    List<DailyPoint> points
) {
    public record DailyPoint(
        LocalDate date,
        long presentCount,
        long lateCount,
        long halfDayCount,
        long absentCount,
        long onLeaveCount,
        double averageWorkingHours,
        double attendancePercentage
    ) {}
}
