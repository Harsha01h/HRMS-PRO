package com.hrmspro.modules.payroll.dto;

import java.util.List;
import java.util.UUID;

public record EmployeeCompensationOverviewResponse(
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String departmentName,
    String designation,
    EmployeeSalaryResponse currentSalary,
    List<EmployeeSalaryResponse> revisionHistory
) {
}
