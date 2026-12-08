package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record StructurePreviewResponse(
    UUID structureId,
    String structureCode,
    String structureName,
    BigDecimal monthlyGross,
    BigDecimal totalEarnings,
    BigDecimal totalDeductions,
    BigDecimal totalEmployerContributions,
    BigDecimal estimatedNetPay,
    List<Line> lines
) {
    public record Line(
        String componentCode,
        String componentName,
        ComponentType componentType,
        CalculationType calculationType,
        CalculationBase calculationBase,
        BigDecimal configuredValue,
        BigDecimal monthlyAmount
    ) {
    }
}
