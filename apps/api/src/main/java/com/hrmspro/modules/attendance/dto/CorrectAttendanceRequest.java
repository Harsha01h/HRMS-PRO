package com.hrmspro.modules.attendance.dto;

import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public record CorrectAttendanceRequest(
    OffsetDateTime checkInTime,
    OffsetDateTime checkOutTime,
    @NotNull(message = "Attendance status is required.")
    AttendanceStatus status,
    @NotBlank(message = "Correction reason is required.")
    @Size(min = 3, max = 500, message = "Correction reason must be between 3 and 500 characters.")
    String reason,
    @Size(max = 500, message = "Remarks must not exceed 500 characters.")
    String remarks
) {}
