package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SalaryComponentRequest(
    @NotBlank @Size(max = 40) String code,
    @NotBlank @Size(max = 120) String name,
    @NotNull ComponentType componentType,
    @NotNull CalculationType calculationType,
    @NotNull CalculationBase calculationBase,
    @NotNull @DecimalMin("0.00") BigDecimal defaultValue,
    boolean proratable,
    boolean taxable,
    boolean statutory,
    boolean active,
    int displayOrder,
    @Size(max = 500) String description
) {
}
