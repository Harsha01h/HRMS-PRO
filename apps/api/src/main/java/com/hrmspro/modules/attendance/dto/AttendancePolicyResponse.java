package com.hrmspro.modules.attendance.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.Set;

public record AttendancePolicyResponse(
    String policyKey,
    String timezone,
    LocalTime workStartTime,
    LocalTime workEndTime,
    Integer gracePeriodMinutes,
    Integer minFullDayMinutes,
    Integer minHalfDayMinutes,
    Set<DayOfWeek> weeklyOffDays,
    OffsetDateTime updatedAt
) {}
