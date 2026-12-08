package com.hrmspro.modules.employee.dto;

import com.hrmspro.modules.employee.domain.EmploymentStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateEmployeeStatusRequest(
    @NotNull(message = "Employment status is required.")
    EmploymentStatus employmentStatus
) {
}
