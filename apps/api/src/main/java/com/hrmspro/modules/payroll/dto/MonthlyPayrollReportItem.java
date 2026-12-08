package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MonthlyPayrollReportItem(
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
    OffsetDateTime finalizedAt
) {
}
