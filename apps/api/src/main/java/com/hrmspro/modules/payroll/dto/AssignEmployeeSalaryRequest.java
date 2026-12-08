package com.hrmspro.modules.payroll.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record AssignEmployeeSalaryRequest(
    @NotNull UUID salaryStructureId,
    @NotNull @DecimalMin("0.01") BigDecimal monthlyGross,
    @NotNull LocalDate effectiveFrom,
    LocalDate effectiveTo,
    @Size(max = 8) String currencyCode,
    @Size(max = 500) String revisionReason
) {
}
