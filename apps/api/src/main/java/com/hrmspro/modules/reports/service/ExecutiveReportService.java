package com.hrmspro.modules.reports.service;

import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.reports.domain.ExecutiveReportType;
import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.dto.ExecutiveReportDtos;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExecutiveReportService {

    private final ExecutiveReportScopeService scopeService;
    private final ExecutiveCoreHrReportService coreHrService;
    private final ExecutiveOperationsReportService opsService;
    private final AttendanceProperties attendanceProperties;
    private final Clock clock;

    public ExecutiveReportService(
        ExecutiveReportScopeService scopeService,
        ExecutiveCoreHrReportService coreHrService,
        ExecutiveOperationsReportService opsService,
        AttendanceProperties attendanceProperties,
        Clock clock
    ) {
        this.scopeService = scopeService;
        this.coreHrService = coreHrService;
        this.opsService = opsService;
        this.attendanceProperties = attendanceProperties;
        this.clock = clock;
    }

    public ExecutiveReportDtos.ReportAccessResponse getAccessMetadata(AuthUserPrincipal principal) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(principal, null, null, null);
        LocalDate today = businessToday();
        return new ExecutiveReportDtos.ReportAccessResponse(
            ctx.mode(),
            ctx.scopeLabel(),
            ctx.allowedReports(),
            scopeService.listAuthorizedDepartments(ctx),
            scopeService.listAuthorizedEmployees(ctx),
            today.minusMonths(11).withDayOfMonth(1),
            today,
            ctx.mode() != com.hrmspro.modules.reports.domain.ReportScopeMode.PERSONAL,
            ctx.mode() != com.hrmspro.modules.reports.domain.ReportScopeMode.PERSONAL
        );
    }

    public ExecutiveReportDtos.ExecutiveOverviewResponse getOverview(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.OVERVIEW, departmentId, employeeId
        );
        ReportGranularity effectiveGranularity = granularity != null ? granularity : ReportGranularity.MONTHLY;
        ReportCalculationSupport.DateWindow win = ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday());

        Long activeHeadcount = null;
        Double attritionRate = null;
        Long activeDepartments = null;
        if (ctx.allowedReports().contains(ExecutiveReportType.WORKFORCE)) {
            var wf = coreHrService.buildWorkforceReport(ctx, win, effectiveGranularity);
            activeHeadcount = wf.activeCount();
            attritionRate = wf.attritionRatePercentage();
            var dr = coreHrService.buildDepartmentReport(ctx, win, effectiveGranularity);
            activeDepartments = dr.activeDepartments();
        }

        var att = coreHrService.buildAttendanceReport(ctx, win, effectiveGranularity);
        var leave = coreHrService.buildLeaveReport(ctx, win, effectiveGranularity);
        var hd = opsService.buildHelpdeskReport(ctx, win, effectiveGranularity, OffsetDateTime.now(clock));

        String currency = null;
        BigDecimal gross = null;
        BigDecimal net = null;
        ExecutiveReportDtos.MoneyDelta netDelta = null;
        if (ctx.allowedReports().contains(ExecutiveReportType.PAYROLL)) {
            var pay = opsService.buildPayrollReport(ctx, win, effectiveGranularity);
            currency = pay.currencyCode();
            gross = pay.totalGrossEarnings();
            net = pay.totalNetPay();
            netDelta = pay.netPayComparison();
        }

        Double fulfillment = null;
        Double offerAccept = null;
        if (ctx.allowedReports().contains(ExecutiveReportType.RECRUITMENT)) {
            var rec = opsService.buildRecruitmentReport(ctx, win, effectiveGranularity);
            fulfillment = rec.vacancyFulfillmentPercentage();
            offerAccept = rec.offerAcceptancePercentage();
        }

        Double docComplete = null;
        Long expiringDocs = null;
        if (ctx.allowedReports().contains(ExecutiveReportType.DOCUMENTS)) {
            var doc = opsService.buildDocumentReport(ctx, businessToday());
            docComplete = doc.completenessPercentage();
            expiringDocs = doc.expiringWithin30DaysCount();
        }

        Map<String, String> defs = new LinkedHashMap<>();
        defs.put("attendance", ExecutiveCoreHrReportService.ATTENDANCE_DEF);
        defs.put("leave", ExecutiveCoreHrReportService.LEAVE_DEF);
        if (ctx.allowedReports().contains(ExecutiveReportType.WORKFORCE)) {
            defs.put("workforce", ExecutiveCoreHrReportService.WORKFORCE_DEF);
        }
        if (ctx.allowedReports().contains(ExecutiveReportType.PAYROLL)) {
            defs.put("payroll", ExecutiveOperationsReportService.PAYROLL_DEF);
        }
        if (ctx.allowedReports().contains(ExecutiveReportType.RECRUITMENT)) {
            defs.put("recruitment", ExecutiveOperationsReportService.RECRUITMENT_DEF);
        }
        if (ctx.allowedReports().contains(ExecutiveReportType.DOCUMENTS)) {
            defs.put("documents", ExecutiveOperationsReportService.DOCUMENTS_DEF);
        }
        defs.put("helpdesk", ExecutiveOperationsReportService.HELPDESK_DEF);

        return new ExecutiveReportDtos.ExecutiveOverviewResponse(
            ctx.mode(),
            ctx.scopeLabel(),
            win.start(),
            win.end(),
            effectiveGranularity,
            ctx.allowedReports(),
            activeHeadcount,
            attritionRate,
            activeDepartments,
            att.attendanceRatePercentage(),
            att.averageWorkingHoursPerShift(),
            leave.totalApprovedDays(),
            leave.overallUtilizationPercentage(),
            currency,
            gross,
            net,
            fulfillment,
            offerAccept,
            docComplete,
            expiringDocs,
            hd.resolutionCompliancePercentage(),
            hd.averageSatisfactionRating(),
            att.attendanceRateComparison(),
            leave.approvedDaysComparison(),
            netDelta,
            hd.ticketVolumeComparison(),
            defs
        );
    }

    public ExecutiveReportDtos.WorkforceReportResponse getWorkforceReport(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.WORKFORCE, departmentId, employeeId
        );
        return coreHrService.buildWorkforceReport(
            ctx,
            ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday()),
            granularity != null ? granularity : ReportGranularity.MONTHLY
        );
    }

    public ExecutiveReportDtos.DepartmentReportResponse getDepartmentReport(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.DEPARTMENTS, departmentId, null
        );
        return coreHrService.buildDepartmentReport(
            ctx,
            ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday()),
            granularity != null ? granularity : ReportGranularity.MONTHLY
        );
    }

    public ExecutiveReportDtos.AttendanceReportAnalyticsResponse getAttendanceReport(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.ATTENDANCE, departmentId, employeeId
        );
        return coreHrService.buildAttendanceReport(
            ctx,
            ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday()),
            granularity != null ? granularity : ReportGranularity.MONTHLY
        );
    }

    public ExecutiveReportDtos.LeaveReportResponse getLeaveReport(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.LEAVE, departmentId, employeeId
        );
        return coreHrService.buildLeaveReport(
            ctx,
            ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday()),
            granularity != null ? granularity : ReportGranularity.MONTHLY
        );
    }

    public ExecutiveReportDtos.PayrollReportResponse getPayrollReport(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.PAYROLL, departmentId, employeeId
        );
        return opsService.buildPayrollReport(
            ctx,
            ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday()),
            granularity != null ? granularity : ReportGranularity.MONTHLY
        );
    }

    public ExecutiveReportDtos.RecruitmentReportResponse getRecruitmentReport(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.RECRUITMENT, departmentId, null
        );
        return opsService.buildRecruitmentReport(
            ctx,
            ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday()),
            granularity != null ? granularity : ReportGranularity.MONTHLY
        );
    }

    public ExecutiveReportDtos.DocumentReportResponse getDocumentReport(
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.DOCUMENTS, departmentId, employeeId
        );
        return opsService.buildDocumentReport(ctx, businessToday());
    }

    public ExecutiveReportDtos.HelpdeskReportAnalyticsResponse getHelpdeskReport(
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportScopeService.ScopeContext ctx = scopeService.resolveScope(
            principal, ExecutiveReportType.HELPDESK, departmentId, employeeId
        );
        return opsService.buildHelpdeskReport(
            ctx,
            ReportCalculationSupport.resolveWindow(startDate, endDate, businessToday()),
            granularity != null ? granularity : ReportGranularity.MONTHLY,
            OffsetDateTime.now(clock)
        );
    }

    LocalDate businessToday() {
        return LocalDate.now(clock.withZone(ZoneId.of(attendanceProperties.getTimezone())));
    }
}
