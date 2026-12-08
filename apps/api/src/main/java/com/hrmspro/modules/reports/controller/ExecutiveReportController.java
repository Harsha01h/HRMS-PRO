package com.hrmspro.modules.reports.controller;

import com.hrmspro.modules.reports.domain.ExecutiveReportType;
import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.dto.ExecutiveReportDtos;
import com.hrmspro.modules.reports.service.ExecutiveReportExportService;
import com.hrmspro.modules.reports.service.ExecutiveReportService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@SecurityRequirement(name = "bearerAuth")
public class ExecutiveReportController {

    private final ExecutiveReportService reportService;
    private final ExecutiveReportExportService exportService;

    public ExecutiveReportController(
        ExecutiveReportService reportService,
        ExecutiveReportExportService exportService
    ) {
        this.reportService = reportService;
        this.exportService = exportService;
    }

    @GetMapping("/access")
    @PreAuthorize("isAuthenticated()")
    public ExecutiveReportDtos.ReportAccessResponse getAccess(
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getAccessMetadata(principal);
    }

    @GetMapping("/overview")
    @PreAuthorize("isAuthenticated()")
    public ExecutiveReportDtos.ExecutiveOverviewResponse getOverview(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getOverview(startDate, endDate, granularity, departmentId, employeeId, principal);
    }

    @GetMapping("/workforce")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public ExecutiveReportDtos.WorkforceReportResponse getWorkforce(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getWorkforceReport(startDate, endDate, granularity, departmentId, employeeId, principal);
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public ExecutiveReportDtos.DepartmentReportResponse getDepartments(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getDepartmentReport(startDate, endDate, granularity, departmentId, principal);
    }

    @GetMapping("/attendance")
    @PreAuthorize("isAuthenticated()")
    public ExecutiveReportDtos.AttendanceReportAnalyticsResponse getAttendance(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getAttendanceReport(startDate, endDate, granularity, departmentId, employeeId, principal);
    }

    @GetMapping("/leave")
    @PreAuthorize("isAuthenticated()")
    public ExecutiveReportDtos.LeaveReportResponse getLeave(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getLeaveReport(startDate, endDate, granularity, departmentId, employeeId, principal);
    }

    @GetMapping("/payroll")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'EMPLOYEE')")
    public ExecutiveReportDtos.PayrollReportResponse getPayroll(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getPayrollReport(startDate, endDate, granularity, departmentId, employeeId, principal);
    }

    @GetMapping("/recruitment")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ExecutiveReportDtos.RecruitmentReportResponse getRecruitment(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getRecruitmentReport(startDate, endDate, granularity, departmentId, principal);
    }

    @GetMapping("/documents")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'EMPLOYEE')")
    public ExecutiveReportDtos.DocumentReportResponse getDocuments(
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getDocumentReport(departmentId, employeeId, principal);
    }

    @GetMapping("/helpdesk")
    @PreAuthorize("isAuthenticated()")
    public ExecutiveReportDtos.HelpdeskReportAnalyticsResponse getHelpdesk(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getHelpdeskReport(startDate, endDate, granularity, departmentId, employeeId, principal);
    }

    @GetMapping("/export/csv")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> exportCsv(
        @RequestParam(defaultValue = "OVERVIEW") ExecutiveReportType reportType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        byte[] csv = exportService.exportCsv(reportType, startDate, endDate, granularity, departmentId, employeeId, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.attachment()
            .filename("hrms-" + reportType.name().toLowerCase(Locale.ROOT) + "-report.csv")
            .build());
        headers.setCacheControl(CacheControl.noStore().mustRevalidate());
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(csv);
    }

    @GetMapping("/export/pdf")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> exportPdf(
        @RequestParam(defaultValue = "OVERVIEW") ExecutiveReportType reportType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "MONTHLY") ReportGranularity granularity,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        byte[] pdf = exportService.exportPdf(reportType, startDate, endDate, granularity, departmentId, employeeId, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
            .filename("hrms-" + reportType.name().toLowerCase(Locale.ROOT) + "-report.pdf")
            .build());
        headers.setCacheControl(CacheControl.noStore().mustRevalidate());
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}
