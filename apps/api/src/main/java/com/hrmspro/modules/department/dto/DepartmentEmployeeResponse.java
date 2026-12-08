package com.hrmspro.modules.department.dto;

import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import java.util.UUID;

public record DepartmentEmployeeResponse(
    UUID id,
    String employeeId,
    String firstName,
    String lastName,
    String email,
    String designation,
    Role role,
    AccountStatus status
) {
}
