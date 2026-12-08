package com.hrmspro.modules.department.dto;

import java.util.UUID;

public record DepartmentHeadSummary(
    UUID id,
    String employeeId,
    String firstName,
    String lastName,
    String email,
    String designation
) {
}
