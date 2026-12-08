package com.hrmspro.modules.leave.dto;

import com.hrmspro.modules.leave.domain.HalfDaySession;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LeaveRequestResponse(
    UUID id,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    UUID departmentId,
    String departmentName,
    UUID leaveTypeId,
    String leaveTypeCode,
    String leaveTypeName,
    boolean paid,
    LocalDate startDate,
    LocalDate endDate,
    BigDecimal totalDays,
    boolean halfDay,
    HalfDaySession halfDaySession,
    String reason,
    LeaveStatus status,
    UUID reviewedByUserId,
    String reviewedByName,
    OffsetDateTime reviewedAt,
    String reviewerComments,
    OffsetDateTime cancelledAt,
    String cancellationReason,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
