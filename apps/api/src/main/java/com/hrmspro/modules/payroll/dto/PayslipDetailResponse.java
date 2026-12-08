package com.hrmspro.modules.payroll.dto;

import com.hrmspro.modules.payroll.domain.PayslipStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record PayslipDetailResponse(
    UUID id,
    UUID payrollRunId,
    UUID payrollRecordId,
    String companyDisplayName,
    String payslipNumber,
    int payrollMonth,
    int payrollYear,
    LocalDate periodStart,
    LocalDate periodEnd,
    String currencyCode,
    PayslipStatus status,
    OffsetDateTime generatedAt,
    OffsetDateTime publishedAt,
    String employeeCode,
    String employeeName,
    String departmentName,
    String designation,
    String salaryStructureName,
    BigDecimal monthlyGrossConfigured,
    BigDecimal scheduledWorkingDays,
    BigDecimal attendedDays,
    BigDecimal paidLeaveDays,
    BigDecimal unpaidLeaveDays,
    BigDecimal absentDays,
    BigDecimal lopDays,
    BigDecimal payableDays,
    BigDecimal totalDaysInBasis,
    BigDecimal grossEarnings,
    BigDecimal totalDeductions,
    BigDecimal lopDeductionAmount,
    BigDecimal employerContributions,
    BigDecimal netPay,
    String calculationNotes,
    List<Line> earnings,
    List<Line> deductions,
    List<Line> employerContributionLines,
    List<AdjustmentLine> adjustments,
    String statutoryDisclaimer
) {
    public record Line(
        String componentCode,
        String componentName,
        BigDecimal configuredValue,
        BigDecimal calculatedAmount,
        boolean prorated
    ) {
    }

    public record AdjustmentLine(
        String adjustmentType,
        String label,
        BigDecimal amount,
        String reason
    ) {
    }
}
