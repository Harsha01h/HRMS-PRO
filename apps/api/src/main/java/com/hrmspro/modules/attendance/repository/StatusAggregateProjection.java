package com.hrmspro.modules.attendance.repository;

import com.hrmspro.modules.attendance.domain.AttendanceStatus;

public interface StatusAggregateProjection {

    AttendanceStatus getStatus();

    Long getCount();

    Long getTotalMinutes();
}
