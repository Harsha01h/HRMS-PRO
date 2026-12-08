package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.ComponentType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PayrollAdjustmentResponse(
    UUID id,
    ComponentType adjustmentType,
    String label,
    BigDecimal amount,
    String reason,
    String createdByEmail,
    OffsetDateTime createdAt
) {
}
