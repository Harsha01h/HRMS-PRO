package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SalaryComponentResponse(
    UUID id,
    String code,
    String name,
    ComponentType componentType,
    CalculationType calculationType,
    CalculationBase calculationBase,
    BigDecimal defaultValue,
    boolean proratable,
    boolean taxable,
    boolean statutory,
    boolean active,
    int displayOrder,
    String description,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
