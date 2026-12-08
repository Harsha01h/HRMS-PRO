package com.hrmspro.modules.attendance.dto;

import com.hrmspro.modules.department.dto.PageResponse;

public record AttendanceReportResponse(
    AttendanceSummaryResponse summary,
    PageResponse<AttendanceReportRowResponse> employees
) {}
