package com.hrmspro.modules.leave.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LeaveBalanceResponse(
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
    Integer year,
    BigDecimal allocatedDays,
    BigDecimal usedDays,
    BigDecimal pendingDays,
    BigDecimal remainingDays,
    BigDecimal availableDays,
    String lastAdjustmentReason,
    String lastAdjustedByName,
    OffsetDateTime lastAdjustedAt
) {}
