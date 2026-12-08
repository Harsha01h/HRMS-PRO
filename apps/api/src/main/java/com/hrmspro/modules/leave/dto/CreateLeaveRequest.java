package com.hrmspro.modules.leave.dto;

import com.hrmspro.modules.leave.domain.HalfDaySession;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record CreateLeaveRequest(
    @NotNull(message = "Leave type is required.")
    UUID leaveTypeId,
    @NotNull(message = "Start date is required.")
    LocalDate startDate,
    @NotNull(message = "End date is required.")
    LocalDate endDate,
    boolean halfDay,
    HalfDaySession halfDaySession,
    @NotBlank(message = "Reason is required.")
    @Size(min = 3, max = 1000, message = "Reason must be between 3 and 1000 characters.")
    String reason
) {}
