package com.hrmspro.modules.employee.dto;

import java.util.UUID;

public record EmployeeManagerSummary(
    UUID id,
    String employeeCode,
    String firstName,
    String lastName,
    String email,
    String designation
) {
}
