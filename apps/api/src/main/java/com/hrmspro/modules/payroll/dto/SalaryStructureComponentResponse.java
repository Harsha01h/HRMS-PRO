package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import java.math.BigDecimal;
import java.util.UUID;

public record SalaryStructureComponentResponse(
    UUID id,
    UUID componentId,
    String componentCode,
    String componentName,
    ComponentType componentType,
    CalculationType effectiveCalculationType,
    CalculationBase effectiveCalculationBase,
    BigDecimal amountOrPercentage,
    boolean proratable,
    int displayOrder
) {
}
