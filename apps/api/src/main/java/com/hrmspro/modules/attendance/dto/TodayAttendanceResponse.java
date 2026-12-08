package com.hrmspro.modules.attendance.dto;

import java.time.LocalDate;

public record TodayAttendanceResponse(
    LocalDate attendanceDate,
    String timezone,
    boolean checkedIn,
    boolean checkedOut,
    boolean canCheckIn,
    boolean canCheckOut,
    String displayStatus,
    AttendanceRecordResponse record,
    AttendancePolicyResponse policy
) {}
