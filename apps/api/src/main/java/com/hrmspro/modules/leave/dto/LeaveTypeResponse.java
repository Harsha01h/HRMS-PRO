package com.hrmspro.modules.leave.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record LeaveTypeResponse(
    UUID id,
    String name,
    String code,
    String description,
    BigDecimal defaultAnnualAllowance,
    Integer maximumConsecutiveDays,
    boolean paid,
    boolean halfDayAllowed,
    boolean active,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
