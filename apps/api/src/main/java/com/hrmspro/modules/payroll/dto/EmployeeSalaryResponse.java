package com.hrmspro.modules.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record EmployeeSalaryResponse(
    UUID id,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String departmentName,
    String designation,
    UUID salaryStructureId,
    String salaryStructureCode,
    String salaryStructureName,
    BigDecimal monthlyGross,
    LocalDate effectiveFrom,
    LocalDate effectiveTo,
    String currencyCode,
    String revisionReason,
    String createdByEmail,
    boolean activeCurrently,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
