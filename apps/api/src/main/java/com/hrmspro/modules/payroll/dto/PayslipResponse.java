package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.PayslipStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PayslipResponse(
    UUID id,
    UUID payrollRecordId,
    UUID payrollRunId,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String departmentName,
    String designation,
    String payslipNumber,
    int payrollMonth,
    int payrollYear,
    String currencyCode,
    PayslipStatus status,
    BigDecimal grossEarnings,
    BigDecimal totalDeductions,
    BigDecimal employerContributions,
    BigDecimal netPay,
    OffsetDateTime generatedAt,
    OffsetDateTime publishedAt
) {
}
