package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.PayrollRecordStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PayrollRecordResponse(
    UUID id,
    UUID payrollRunId,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String departmentName,
    String designation,
    String salaryStructureName,
    String currencyCode,
    BigDecimal monthlyGrossConfigured,
    LocalDate periodStart,
    LocalDate periodEnd,
    BigDecimal scheduledWorkingDays,
    BigDecimal attendedDays,
    BigDecimal paidLeaveDays,
    BigDecimal unpaidLeaveDays,
    BigDecimal absentDays,
    BigDecimal lopDays,
    BigDecimal payableDays,
    BigDecimal totalDaysInBasis,
    BigDecimal proratedGross,
    BigDecimal totalEarnings,
    BigDecimal totalDeductions,
    BigDecimal lopDeductionAmount,
    BigDecimal manualEarningsAdjustment,
    BigDecimal manualDeductionsAdjustment,
    BigDecimal employerContributions,
    BigDecimal netPay,
    PayrollRecordStatus status,
    String warningMessage,
    boolean locked,
    OffsetDateTime calculatedAt
) {
}
