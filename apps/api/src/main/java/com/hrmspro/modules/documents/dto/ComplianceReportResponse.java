package com.hrmspro.modules.documents.dto;

import java.util.List;
import java.util.UUID;

public record ComplianceReportResponse(
    String disclaimer,
    int requiredCategoryCount,
    long totalEvaluatedEmployees,
    long fullyCoveredEmployees,
    double overallCompletenessPercentage,
    List<CategoryCoverageItem> categoryCoverage,
    List<DepartmentComplianceItem> departmentCompliance,
    List<EmployeeComplianceItem> employeeCompliance,
    List<DocumentResponse> pendingVerificationItems,
    List<DocumentResponse> rejectedItems
) {
    public record CategoryCoverageItem(
        UUID categoryId,
        String categoryCode,
        String categoryName,
        long verifiedCount,
        long pendingCount,
        long missingCount,
        double coveragePercentage
    ) {
    }

    public record DepartmentComplianceItem(
        String departmentCode,
        String departmentName,
        long employeeCount,
        long fullyCoveredEmployees,
        double completenessPercentage
    ) {
    }

    public record EmployeeComplianceItem(
        UUID employeeId,
        String employeeCode,
        String employeeName,
        String departmentName,
        int requiredCategoriesTotal,
        int verifiedCategoriesCount,
        double completenessPercentage,
        List<String> missingCategories
    ) {
    }
}
