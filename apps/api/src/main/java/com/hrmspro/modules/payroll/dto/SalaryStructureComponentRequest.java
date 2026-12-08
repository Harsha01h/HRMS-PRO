package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record SalaryStructureComponentRequest(
    @NotNull UUID componentId,
    CalculationType overrideCalculationType,
    CalculationBase overrideCalculationBase,
    @NotNull @DecimalMin("0.00") BigDecimal amountOrPercentage,
    boolean proratable,
    int displayOrder
) {
}
