package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.ComponentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record PayrollAdjustmentRequest(
    @NotNull ComponentType adjustmentType,
    @NotBlank @Size(max = 140) String label,
    @NotNull @DecimalMin("0.01") BigDecimal amount,
    @NotBlank @Size(max = 500) String reason
) {
}
