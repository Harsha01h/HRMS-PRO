package com.hrmspro.modules.recruitment.dto;

import com.hrmspro.modules.employee.domain.EmploymentStatus;
import java.time.LocalDate;
import java.util.UUID;

public record HireCandidateResponse(
    UUID applicationId,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String employeeEmail,
    String departmentName,
    String designation,
    LocalDate dateOfJoining,
    EmploymentStatus employmentStatus,
    boolean salaryAssigned,
    UUID employeeSalaryId
) {
}
