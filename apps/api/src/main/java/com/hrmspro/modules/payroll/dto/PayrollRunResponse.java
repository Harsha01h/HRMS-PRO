package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import com.hrmspro.modules.payroll.domain.ProrationBasis;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PayrollRunResponse(
    UUID id,
    int payrollMonth,
    int payrollYear,
    LocalDate periodStart,
    LocalDate periodEnd,
    int totalCalendarDays,
    int totalWorkingDays,
    ProrationBasis prorationBasis,
    String currencyCode,
    PayrollRunStatus status,
    int totalEmployees,
    int flaggedEmployees,
    BigDecimal totalGrossEarnings,
    BigDecimal totalDeductions,
    BigDecimal totalEmployerContributions,
    BigDecimal totalNetPay,
    String notes,
    String failureReason,
    String initiatedByEmail,
    String approvedByEmail,
    OffsetDateTime approvedAt,
    String finalizedByEmail,
    OffsetDateTime finalizedAt,
    long publishedPayslipsCount,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
