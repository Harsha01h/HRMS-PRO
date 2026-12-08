package com.hrmspro.modules.attendance.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

public record AttendancePolicyRequest(
    @NotBlank(message = "Timezone is required.")
    String timezone,
    @NotNull(message = "Work start time is required.")
    LocalTime workStartTime,
    @NotNull(message = "Work end time is required.")
    LocalTime workEndTime,
    @NotNull(message = "Grace period minutes is required.")
    @Min(value = 0, message = "Grace period must be at least 0 minutes.")
    @Max(value = 180, message = "Grace period must not exceed 180 minutes.")
    Integer gracePeriodMinutes,
    @NotNull(message = "Minimum full-day minutes is required.")
    @Min(value = 60, message = "Minimum full-day minutes must be at least 60.")
    @Max(value = 720, message = "Minimum full-day minutes must not exceed 720.")
    Integer minFullDayMinutes,
    @NotNull(message = "Minimum half-day minutes is required.")
    @Min(value = 30, message = "Minimum half-day minutes must be at least 30.")
    @Max(value = 480, message = "Minimum half-day minutes must not exceed 480.")
    Integer minHalfDayMinutes,
    @NotEmpty(message = "Select at least one weekly-off day.")
    Set<DayOfWeek> weeklyOffDays
) {}
