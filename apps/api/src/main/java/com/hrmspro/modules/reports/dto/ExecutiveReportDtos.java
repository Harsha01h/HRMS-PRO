package com.hrmspro.modules.reports.dto;

import com.hrmspro.modules.reports.domain.ExecutiveReportType;
import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.domain.ReportScopeMode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ExecutiveReportDtos {

    private ExecutiveReportDtos() {
    }

    public record DepartmentOption(UUID id, String code, String name) {
    }

    public record EmployeeOption(UUID id, String employeeCode, String fullName, UUID departmentId) {
    }

    public record ReportAccessResponse(
        ReportScopeMode scopeMode,
        String scopeLabel,
        List<ExecutiveReportType> allowedReports,
        List<DepartmentOption> departments,
        List<EmployeeOption> employees,
        LocalDate defaultStartDate,
        LocalDate defaultEndDate,
        boolean canFilterEmployee,
        boolean canFilterDepartment
    ) {
    }

    public record LabelCountItem(String label, long count, double percentage) {
    }

    public record PeriodDelta(
        LocalDate previousStartDate,
        LocalDate previousEndDate,
        double currentValue,
        double previousValue,
        double absoluteDelta,
        Double percentageChange
    ) {
    }

    public record MoneyDelta(
        LocalDate previousStartDate,
        LocalDate previousEndDate,
        BigDecimal currentValue,
        BigDecimal previousValue,
        BigDecimal absoluteDelta,
        Double percentageChange
    ) {
    }

    public record WorkforceTrendPoint(String period, long joinedCount, long exitedCount, long cumulativeHeadcount) {
    }

    public record WorkforceDepartmentRow(
        UUID departmentId,
        String departmentCode,
        String departmentName,
        long totalCount,
        long activeCount,
        long onLeaveCount,
        long inactiveCount,
        long terminatedCount
    ) {
    }

    public record WorkforceReportResponse(
        ReportScopeMode scopeMode,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        long totalHeadcount,
        long activeCount,
        long inactiveCount,
        long onLeaveCount,
        long terminatedCount,
        long joinedInPeriod,
        long exitedInPeriod,
        double attritionRatePercentage,
        double averageHeadcountDenominator,
        String metricDefinition,
        List<LabelCountItem> byStatus,
        List<LabelCountItem> byEmploymentType,
        List<WorkforceTrendPoint> trend,
        List<WorkforceDepartmentRow> departmentBreakdown,
        PeriodDelta joiningComparison
    ) {
    }

    public record DepartmentSummaryRow(
        UUID departmentId,
        String departmentCode,
        String departmentName,
        String status,
        String headName,
        long totalEmployees,
        long activeEmployees,
        long onLeaveEmployees,
        long inactiveEmployees,
        long terminatedEmployees,
        long joinedInPeriod,
        double headcountSharePercentage
    ) {
    }

    public record DepartmentGrowthPoint(String period, String departmentName, long joinedCount) {
    }

    public record DepartmentReportResponse(
        ReportScopeMode scopeMode,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        long totalDepartments,
        long activeDepartments,
        long inactiveDepartments,
        long totalEmployeesInScope,
        String metricDefinition,
        List<DepartmentSummaryRow> departments,
        List<DepartmentGrowthPoint> growthTrend
    ) {
    }

    public record AttendanceTrendPoint(
        String period,
        long presentCount,
        long lateCount,
        long halfDayCount,
        long absentCount,
        long onLeaveCount,
        double workingHours,
        double attendanceRatePercentage
    ) {
    }

    public record AttendanceDepartmentRow(
        String departmentName,
        long totalRecords,
        long countableDays,
        long presentCount,
        long lateCount,
        long halfDayCount,
        long absentCount,
        long onLeaveCount,
        double workingHours,
        double averageWorkingHoursPerShift,
        double attendanceRatePercentage
    ) {
    }

    public record AttendanceReportAnalyticsResponse(
        ReportScopeMode scopeMode,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        long totalRecords,
        long countableDays,
        long presentCount,
        long lateCount,
        long halfDayCount,
        long absentCount,
        long onLeaveCount,
        double totalWorkingHours,
        double averageWorkingHoursPerShift,
        double attendanceRatePercentage,
        double punctualityRatePercentage,
        String metricDefinition,
        List<LabelCountItem> statusBreakdown,
        List<AttendanceTrendPoint> trend,
        List<AttendanceDepartmentRow> departmentBreakdown,
        PeriodDelta attendanceRateComparison
    ) {
    }

    public record LeaveTypeRow(
        String leaveTypeCode,
        String leaveTypeName,
        boolean paid,
        long requestCount,
        long approvedCount,
        BigDecimal approvedDays,
        BigDecimal balanceAllocatedDays,
        BigDecimal balanceUsedDays,
        BigDecimal balancePendingDays,
        BigDecimal balanceRemainingDays,
        double utilizationPercentage
    ) {
    }

    public record LeaveTrendPoint(
        String period,
        long totalRequests,
        long approvedCount,
        long rejectedCount,
        long pendingCount,
        BigDecimal approvedDays
    ) {
    }

    public record LeaveReportResponse(
        ReportScopeMode scopeMode,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        int balanceYear,
        long totalRequests,
        long approvedCount,
        long rejectedCount,
        long pendingCount,
        long cancelledCount,
        double approvalRatePercentage,
        BigDecimal totalApprovedDays,
        BigDecimal totalAllocatedDays,
        BigDecimal totalUsedDays,
        BigDecimal totalRemainingDays,
        double overallUtilizationPercentage,
        String metricDefinition,
        List<LeaveTypeRow> byLeaveType,
        List<LabelCountItem> byStatus,
        List<LeaveTrendPoint> trend,
        PeriodDelta approvedDaysComparison
    ) {
    }

    public record PayrollPeriodPoint(
        String period,
        int runsOrPayslipsCount,
        long coveredEmployeesCount,
        BigDecimal grossEarnings,
        BigDecimal totalDeductions,
        BigDecimal employerContributions,
        BigDecimal netPay
    ) {
    }

    public record PayrollDepartmentRow(
        String departmentName,
        long employeeRecordsCount,
        BigDecimal grossEarnings,
        BigDecimal totalDeductions,
        BigDecimal employerContributions,
        BigDecimal netPay,
        double netSharePercentage
    ) {
    }

    public record PayrollReportResponse(
        ReportScopeMode scopeMode,
        boolean personalPayslipsOnly,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        String currencyCode,
        long recordsCount,
        BigDecimal totalGrossEarnings,
        BigDecimal totalDeductions,
        BigDecimal totalEmployerContributions,
        BigDecimal totalNetPay,
        BigDecimal averageNetPay,
        String metricDefinition,
        List<PayrollPeriodPoint> periodTrend,
        List<PayrollDepartmentRow> departmentExpenses,
        MoneyDelta netPayComparison
    ) {
    }

    public record RecruitmentDepartmentRow(
        String departmentName,
        long openJobs,
        long totalVacancies,
        long filledVacancies,
        long applicationsCount,
        long hiredCount
    ) {
    }

    public record RecruitmentTrendPoint(String period, long applicationsCount, long hiredCount) {
    }

    public record RecruitmentReportResponse(
        ReportScopeMode scopeMode,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        long openJobsCount,
        long totalVacancies,
        long filledVacancies,
        double vacancyFulfillmentPercentage,
        long totalApplications,
        long shortlistedCount,
        long hiredCount,
        long decidedOffersCount,
        long acceptedOffersCount,
        double offerAcceptancePercentage,
        Double averageTimeToHireDays,
        long timeToHireEvaluatedCount,
        String metricDefinition,
        List<LabelCountItem> stageFunnel,
        List<LabelCountItem> sourceBreakdown,
        List<RecruitmentTrendPoint> hiringTrend,
        List<RecruitmentDepartmentRow> departmentBreakdown
    ) {
    }

    public record DocumentCategoryRow(
        String categoryCode,
        String categoryName,
        String categoryType,
        boolean required,
        long totalCount,
        long verifiedCount,
        long pendingCount,
        long expiringSoonCount,
        long expiredCount
    ) {
    }

    public record DocumentReportResponse(
        ReportScopeMode scopeMode,
        boolean personalDocumentsOnly,
        long totalDocuments,
        long verifiedCount,
        long pendingVerificationCount,
        long rejectedCount,
        long expiringWithin30DaysCount,
        long expiredCount,
        long archivedCount,
        long overdueRequestsCount,
        long mandatoryCategoriesCount,
        double completenessPercentage,
        String metricDefinition,
        List<LabelCountItem> statusBreakdown,
        List<DocumentCategoryRow> categoryBreakdown
    ) {
    }

    public record HelpdeskTrendPoint(String period, long createdCount, long resolvedCount, long breachedCount) {
    }

    public record HelpdeskCategoryRow(
        String categoryCode,
        String categoryName,
        long totalCount,
        long activeCount,
        long resolvedOrClosedCount,
        long breachedCount
    ) {
    }

    public record HelpdeskReportAnalyticsResponse(
        ReportScopeMode scopeMode,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        long totalAuthorizedTickets,
        long openOrActiveTickets,
        long resolvedOrClosedTickets,
        long activeOverdueTickets,
        long reopenedTickets,
        long firstResponseEvaluatedCount,
        long firstResponseExcludedMissingCount,
        double averageFirstResponseMinutes,
        double firstResponseCompliancePercentage,
        long resolutionEvaluatedCount,
        long resolutionExcludedMissingCount,
        double averageResolutionMinutes,
        double resolutionCompliancePercentage,
        Double averageSatisfactionRating,
        long feedbackCount,
        String metricDefinition,
        List<HelpdeskTrendPoint> volumeTrend,
        List<HelpdeskCategoryRow> categoryBreakdown,
        List<LabelCountItem> priorityBreakdown,
        PeriodDelta ticketVolumeComparison
    ) {
    }

    public record ExecutiveOverviewResponse(
        ReportScopeMode scopeMode,
        String scopeLabel,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        List<ExecutiveReportType> allowedReports,
        Long activeHeadcount,
        Double attritionRatePercentage,
        Long activeDepartmentsCount,
        Double attendanceRatePercentage,
        Double averageWorkingHoursPerShift,
        BigDecimal approvedLeaveDays,
        Double leaveUtilizationPercentage,
        String currencyCode,
        BigDecimal totalGrossEarnings,
        BigDecimal totalNetPay,
        Double vacancyFulfillmentPercentage,
        Double offerAcceptancePercentage,
        Double documentCompletenessPercentage,
        Long expiringDocumentsCount,
        Double helpdeskSlaCompliancePercentage,
        Double helpdeskAverageCsat,
        PeriodDelta attendanceComparison,
        PeriodDelta approvedLeaveComparison,
        MoneyDelta netPayrollComparison,
        PeriodDelta helpdeskVolumeComparison,
        Map<String, String> metricDefinitions
    ) {
    }
}
