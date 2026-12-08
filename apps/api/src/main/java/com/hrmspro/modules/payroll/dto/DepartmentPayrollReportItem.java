package com.hrmspro.modules.payroll.dto;

import java.math.BigDecimal;

public record DepartmentPayrollReportItem(
    String departmentName,
    int employeeCount,
    BigDecimal totalGrossEarnings,
    BigDecimal totalDeductions,
    BigDecimal totalEmployerContributions,
    BigDecimal totalNetPay
) {
}
