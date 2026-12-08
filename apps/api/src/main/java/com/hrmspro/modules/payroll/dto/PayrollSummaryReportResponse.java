package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import java.math.BigDecimal;
import java.util.UUID;

public record PayrollSummaryReportResponse(
    UUID payrollRunId,
    int payrollMonth,
    int payrollYear,
    PayrollRunStatus status,
    String currencyCode,
    int totalEmployees,
    int flaggedEmployees,
    BigDecimal totalGrossEarnings,
    BigDecimal totalDeductions,
    BigDecimal totalEmployerContributions,
    BigDecimal totalNetPay,
    BigDecimal averageNetPay,
    BigDecimal totalLopDays,
    BigDecimal totalPaidLeaveDays,
    BigDecimal totalUnpaidLeaveDays
) {
}
