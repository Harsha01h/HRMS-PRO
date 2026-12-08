package com.hrmspro.modules.attendance.repository;

import java.util.UUID;

public interface EmployeeReportProjection {

    UUID getEmployeeId();

    String getEmployeeCode();

    String getFirstName();

    String getLastName();

    UUID getDepartmentId();

    String getDepartmentName();

    Long getTotalRecords();

    Long getPresentCount();

    Long getLateCount();

    Long getHalfDayCount();

    Long getAbsentCount();

    Long getOnLeaveCount();

    Long getHolidayCount();

    Long getWeeklyOffCount();

    Long getTotalWorkingMinutes();
}
