package com.hrmspro.modules.payroll.dto;

import jakarta.validation.constraints.Size;

public record PayrollActionRequest(
    @Size(max = 1000) String notes
) {
}
