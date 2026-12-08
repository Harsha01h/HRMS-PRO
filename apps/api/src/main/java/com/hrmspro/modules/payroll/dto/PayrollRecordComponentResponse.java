package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import java.math.BigDecimal;
import java.util.UUID;

public record PayrollRecordComponentResponse(
    UUID id,
    UUID salaryComponentId,
    String componentCode,
    String componentName,
    ComponentType componentType,
    CalculationType calculationType,
    CalculationBase calculationBase,
    BigDecimal configuredValue,
    BigDecimal baseMonthlyAmount,
    BigDecimal calculatedAmount,
    boolean prorated,
    int displayOrder
) {
}
