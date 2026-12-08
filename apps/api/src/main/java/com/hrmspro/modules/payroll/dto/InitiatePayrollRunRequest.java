package com.hrmspro.modules.payroll.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record InitiatePayrollRunRequest(
    @Min(1) @Max(12) int month,
    @Min(2000) @Max(2100) int year,
    @Size(max = 1000) String notes
) {
}
