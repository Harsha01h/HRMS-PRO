package com.hrmspro.modules.dashboard.dto;

public record DepartmentDistributionItem(
    String departmentCode,
    String departmentName,
    long totalEmployees,
    long activeEmployees
) {}
