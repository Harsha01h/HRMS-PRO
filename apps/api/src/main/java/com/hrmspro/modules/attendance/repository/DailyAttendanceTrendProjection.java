package com.hrmspro.modules.attendance.repository;

import java.time.LocalDate;

public interface DailyAttendanceTrendProjection {

    LocalDate getAttendanceDate();

    Long getPresentCount();

    Long getLateCount();

    Long getHalfDayCount();

    Long getAbsentCount();

    Long getOnLeaveCount();

    Long getTotalWorkingMinutes();
}
