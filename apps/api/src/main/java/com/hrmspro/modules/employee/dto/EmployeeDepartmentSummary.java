package com.hrmspro.modules.employee.dto;

import java.util.UUID;

public record EmployeeDepartmentSummary(
    UUID id,
    String departmentName,
    String departmentCode
) {
}
