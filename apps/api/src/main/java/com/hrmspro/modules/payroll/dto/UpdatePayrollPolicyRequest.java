package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.ProrationBasis;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdatePayrollPolicyRequest(
    @NotBlank @Size(max = 8) String currencyCode,
    @NotNull ProrationBasis prorationBasis,
    boolean treatMissingAttendanceAsAbsent,
    boolean autoPublishPayslipsOnFinalize,
    boolean enableLateDeduction,
    @Min(1) int lateThresholdDays,
    @NotNull @DecimalMin("0.00") BigDecimal latePenaltyFractionPerUnit,
    boolean enableOvertimePay,
    @NotNull @DecimalMin("1.00") BigDecimal overtimeMultiplier,
    @NotBlank @Size(max = 160) String companyDisplayName
) {
}
