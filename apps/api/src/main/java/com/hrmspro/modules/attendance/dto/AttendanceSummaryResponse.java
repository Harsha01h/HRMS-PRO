package com.hrmspro.modules.attendance.dto;

import java.time.LocalDate;

public record AttendanceSummaryResponse(
    LocalDate startDate,
    LocalDate endDate,
    long totalRecords,
    long presentCount,
    long lateCount,
    long halfDayCount,
    long absentCount,
    long onLeaveCount,
    long holidayCount,
    long weeklyOffCount,
    long totalWorkingMinutes,
    double averageWorkingMinutes,
    double attendancePercentage
) {}
