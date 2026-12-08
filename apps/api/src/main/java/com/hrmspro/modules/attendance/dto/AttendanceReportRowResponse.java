package com.hrmspro.modules.attendance.dto;

import java.util.UUID;

public record AttendanceReportRowResponse(
    UUID employeeId,
    String employeeCode,
    String employeeName,
    UUID departmentId,
    String departmentName,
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
