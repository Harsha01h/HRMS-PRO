package com.hrmspro.modules.reports.service;

import com.hrmspro.modules.reports.domain.ExecutiveReportType;
import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.dto.ExecutiveReportDtos;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExecutiveReportExportService {

    private static final float MARGIN = 40f;
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float CONTENT_WIDTH = PAGE_WIDTH - (MARGIN * 2);

    private final ExecutiveReportService reportService;

    public ExecutiveReportExportService(ExecutiveReportService reportService) {
        this.reportService = reportService;
    }

    public byte[] exportCsv(
        ExecutiveReportType reportType,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        TabularExport table = buildTabularExport(reportType, startDate, endDate, granularity, departmentId, employeeId, principal);
        StringBuilder sb = new StringBuilder();
        appendRow(sb, table.headers());
        for (List<String> row : table.rows()) {
            appendRow(sb, row);
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportPdf(
        ExecutiveReportType reportType,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        TabularExport table = buildTabularExport(reportType, startDate, endDate, granularity, departmentId, employeeId, principal);

        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);

            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);
            PDPageContentStream cs = new PDPageContentStream(doc, page);

            float y = PAGE_HEIGHT - MARGIN;
            cs.setNonStrokingColor(new Color(23, 37, 84));
            cs.addRect(MARGIN, y - 48, CONTENT_WIDTH, 48);
            cs.fill();

            cs.setNonStrokingColor(Color.WHITE);
            drawText(cs, bold, 14, MARGIN + 12, y - 20, "HRMS Pro - " + table.title());
            drawText(cs, regular, 9, MARGIN + 12, y - 36, "Scope: " + table.scopeLabel() + "  |  Period: " + table.periodLabel());

            y -= 66;
            cs.setNonStrokingColor(new Color(30, 41, 59));
            for (String line : wrapLine(table.definition(), 95)) {
                drawText(cs, regular, 8.5f, MARGIN, y, line);
                y -= 12;
            }
            y -= 8;

            // Summary KPI block
            cs.setNonStrokingColor(new Color(241, 245, 249));
            float kpiBoxHeight = Math.max(26f, table.kpis().size() * 14f + 10f);
            cs.addRect(MARGIN, y - kpiBoxHeight, CONTENT_WIDTH, kpiBoxHeight);
            cs.fill();
            cs.setNonStrokingColor(new Color(15, 23, 42));
            float ky = y - 14;
            for (String kpi : table.kpis()) {
                drawText(cs, bold, 9f, MARGIN + 10, ky, kpi);
                ky -= 14;
            }
            y -= (kpiBoxHeight + 18);

            // Table Header
            int colCount = Math.max(1, table.headers().size());
            float colWidth = CONTENT_WIDTH / colCount;
            drawTableRow(cs, bold, 8f, y, colWidth, table.headers(), true);
            y -= 18;

            for (List<String> row : table.rows()) {
                if (y < MARGIN + 30) {
                    cs.close();
                    page = new PDPage(PDRectangle.A4);
                    doc.addPage(page);
                    cs = new PDPageContentStream(doc, page);
                    y = PAGE_HEIGHT - MARGIN;
                    drawTableRow(cs, bold, 8f, y, colWidth, table.headers(), true);
                    y -= 18;
                }
                drawTableRow(cs, regular, 8f, y, colWidth, row, false);
                y -= 15;
            }

            cs.close();
            doc.save(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate PDF report: " + ex.getMessage());
        }
    }

    private TabularExport buildTabularExport(
        ExecutiveReportType reportType,
        LocalDate startDate,
        LocalDate endDate,
        ReportGranularity granularity,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        ExecutiveReportType effectiveType = reportType != null ? reportType : ExecutiveReportType.OVERVIEW;
        ReportGranularity gran = granularity != null ? granularity : ReportGranularity.MONTHLY;

        return switch (effectiveType) {
            case OVERVIEW -> {
                var o = reportService.getOverview(startDate, endDate, gran, departmentId, employeeId, principal);
                List<List<String>> rows = new ArrayList<>();
                if (o.activeHeadcount() != null) {
                    rows.add(List.of("Workforce Active Headcount", String.valueOf(o.activeHeadcount()), "Attrition %: " + o.attritionRatePercentage()));
                }
                if (o.activeDepartmentsCount() != null) {
                    rows.add(List.of("Active Departments", String.valueOf(o.activeDepartmentsCount()), "-"));
                }
                rows.add(List.of("Attendance Rate %", String.valueOf(o.attendanceRatePercentage()), "Avg Working Hrs: " + o.averageWorkingHoursPerShift()));
                rows.add(List.of("Approved Leave Days", String.valueOf(o.approvedLeaveDays()), "Utilization %: " + o.leaveUtilizationPercentage()));
                if (o.totalNetPay() != null) {
                    rows.add(List.of("Net Payroll (" + o.currencyCode() + ")", String.valueOf(o.totalNetPay()), "Gross: " + o.totalGrossEarnings()));
                }
                if (o.vacancyFulfillmentPercentage() != null) {
                    rows.add(List.of("Vacancy Fulfillment %", String.valueOf(o.vacancyFulfillmentPercentage()), "Offer Acceptance %: " + o.offerAcceptancePercentage()));
                }
                if (o.documentCompletenessPercentage() != null) {
                    rows.add(List.of("Document Completeness %", String.valueOf(o.documentCompletenessPercentage()), "Expiring Soon: " + o.expiringDocumentsCount()));
                }
                rows.add(List.of("Helpdesk SLA Compliance %", String.valueOf(o.helpdeskSlaCompliancePercentage()), "Avg CSAT: " + (o.helpdeskAverageCsat() != null ? o.helpdeskAverageCsat() : "N/A")));
                yield new TabularExport(
                    "Executive Overview Report",
                    o.scopeLabel(),
                    o.startDate() + " to " + o.endDate(),
                    "Authorized multi-module executive KPI snapshot respecting strict role boundaries.",
                    List.of("Scope: " + o.scopeLabel(), "Period: " + o.startDate() + " to " + o.endDate()),
                    List.of("Metric", "Primary Value", "Secondary Detail"),
                    rows
                );
            }
            case WORKFORCE -> {
                var w = reportService.getWorkforceReport(startDate, endDate, gran, departmentId, employeeId, principal);
                List<List<String>> rows = w.departmentBreakdown().stream()
                    .map(d -> List.of(d.departmentCode(), d.departmentName(), str(d.totalCount()), str(d.activeCount()), str(d.onLeaveCount()), str(d.terminatedCount())))
                    .toList();
                yield new TabularExport(
                    "Workforce Analytics Report",
                    w.scopeMode().name(),
                    w.startDate() + " to " + w.endDate(),
                    w.metricDefinition(),
                    List.of("Total Headcount: " + w.totalHeadcount() + " | Active: " + w.activeCount() + " | Joined: " + w.joinedInPeriod() + " | Exited: " + w.exitedInPeriod() + " | Attrition: " + w.attritionRatePercentage() + "%"),
                    List.of("Dept Code", "Department", "Total", "Active", "On Leave", "Terminated"),
                    rows
                );
            }
            case DEPARTMENTS -> {
                var dr = reportService.getDepartmentReport(startDate, endDate, gran, departmentId, principal);
                List<List<String>> rows = dr.departments().stream()
                    .map(d -> List.of(d.departmentCode(), d.departmentName(), d.status(), str(d.totalEmployees()), str(d.activeEmployees()), str(d.joinedInPeriod()), d.headcountSharePercentage() + "%"))
                    .toList();
                yield new TabularExport(
                    "Department Distribution Report",
                    dr.scopeMode().name(),
                    dr.startDate() + " to " + dr.endDate(),
                    dr.metricDefinition(),
                    List.of("Total Departments: " + dr.totalDepartments() + " | Active: " + dr.activeDepartments() + " | Scoped Employees: " + dr.totalEmployeesInScope()),
                    List.of("Code", "Department", "Status", "Total", "Active", "Joined", "Share %"),
                    rows
                );
            }
            case ATTENDANCE -> {
                var a = reportService.getAttendanceReport(startDate, endDate, gran, departmentId, employeeId, principal);
                List<List<String>> rows = a.departmentBreakdown().stream()
                    .map(d -> List.of(d.departmentName(), str(d.totalRecords()), str(d.presentCount()), str(d.lateCount()), str(d.absentCount()), str(d.workingHours()), d.attendanceRatePercentage() + "%"))
                    .toList();
                yield new TabularExport(
                    "Attendance Analytics Report",
                    a.scopeMode().name(),
                    a.startDate() + " to " + a.endDate(),
                    a.metricDefinition(),
                    List.of("Attendance Rate: " + a.attendanceRatePercentage() + "% | Punctuality: " + a.punctualityRatePercentage() + "% | Avg Shift Hrs: " + a.averageWorkingHoursPerShift()),
                    List.of("Department", "Records", "Present", "Late", "Absent", "Hours", "Rate %"),
                    rows
                );
            }
            case LEAVE -> {
                var l = reportService.getLeaveReport(startDate, endDate, gran, departmentId, employeeId, principal);
                List<List<String>> rows = l.byLeaveType().stream()
                    .map(t -> List.of(t.leaveTypeCode(), t.leaveTypeName(), str(t.requestCount()), str(t.approvedCount()), str(t.approvedDays()), str(t.balanceAllocatedDays()), str(t.balanceUsedDays()), t.utilizationPercentage() + "%"))
                    .toList();
                yield new TabularExport(
                    "Leave Utilization Report",
                    l.scopeMode().name(),
                    l.startDate() + " to " + l.endDate(),
                    l.metricDefinition(),
                    List.of("Total Requests: " + l.totalRequests() + " | Approved Days: " + l.totalApprovedDays() + " | Approval Rate: " + l.approvalRatePercentage() + "% | Utilization: " + l.overallUtilizationPercentage() + "%"),
                    List.of("Code", "Leave Type", "Requests", "Approved", "Appr Days", "Allocated", "Used", "Util %"),
                    rows
                );
            }
            case PAYROLL -> {
                var p = reportService.getPayrollReport(startDate, endDate, gran, departmentId, employeeId, principal);
                List<List<String>> rows = p.personalPayslipsOnly() || p.departmentExpenses().isEmpty()
                    ? p.periodTrend().stream()
                        .map(t -> List.of(t.period(), str(t.runsOrPayslipsCount()), str(t.coveredEmployeesCount()), str(t.grossEarnings()), str(t.totalDeductions()), str(t.netPay())))
                        .toList()
                    : p.departmentExpenses().stream()
                        .map(d -> List.of(d.departmentName(), str(d.employeeRecordsCount()), str(d.grossEarnings()), str(d.totalDeductions()), str(d.netPay()), d.netSharePercentage() + "%"))
                        .toList();
                List<String> headers = p.personalPayslipsOnly() || p.departmentExpenses().isEmpty()
                    ? List.of("Period", "Count", "Covered", "Gross (" + p.currencyCode() + ")", "Deductions", "Net Pay")
                    : List.of("Department", "Records", "Gross (" + p.currencyCode() + ")", "Deductions", "Net Pay", "Share %");
                yield new TabularExport(
                    p.personalPayslipsOnly() ? "Personal Payslip Summary" : "Executive Payroll Expense Report",
                    p.scopeMode().name(),
                    p.startDate() + " to " + p.endDate(),
                    p.metricDefinition(),
                    List.of("Records: " + p.recordsCount() + " | Gross: " + p.currencyCode() + " " + p.totalGrossEarnings() + " | Net: " + p.currencyCode() + " " + p.totalNetPay()),
                    headers,
                    rows
                );
            }
            case RECRUITMENT -> {
                var r = reportService.getRecruitmentReport(startDate, endDate, gran, departmentId, principal);
                List<List<String>> rows = r.departmentBreakdown().stream()
                    .map(d -> List.of(d.departmentName(), str(d.openJobs()), str(d.totalVacancies()), str(d.filledVacancies()), str(d.applicationsCount()), str(d.hiredCount())))
                    .toList();
                yield new TabularExport(
                    "Recruitment Funnel & Hiring Report",
                    r.scopeMode().name(),
                    r.startDate() + " to " + r.endDate(),
                    r.metricDefinition(),
                    List.of("Fulfillment: " + r.vacancyFulfillmentPercentage() + "% | Offer Accept: " + r.offerAcceptancePercentage() + "% | Mean Time-to-Hire: " + (r.averageTimeToHireDays() != null ? r.averageTimeToHireDays() + "d" : "N/A")),
                    List.of("Department", "Open Jobs", "Vacancies", "Filled", "Applications", "Hired"),
                    rows
                );
            }
            case DOCUMENTS -> {
                var d = reportService.getDocumentReport(departmentId, employeeId, principal);
                List<List<String>> rows = d.categoryBreakdown().stream()
                    .map(c -> List.of(c.categoryCode(), c.categoryName(), c.categoryType(), str(c.totalCount()), str(c.verifiedCount()), str(c.expiringSoonCount()), str(c.expiredCount())))
                    .toList();
                yield new TabularExport(
                    d.personalDocumentsOnly() ? "My Document Compliance Report" : "Organization Document Compliance Report",
                    d.scopeMode().name(),
                    "As of Current Business Date",
                    d.metricDefinition(),
                    List.of("Active Docs: " + d.totalDocuments() + " | Verified: " + d.verifiedCount() + " | Expiring 30d: " + d.expiringWithin30DaysCount() + " | Completeness: " + d.completenessPercentage() + "%"),
                    List.of("Code", "Category", "Type", "Total", "Verified", "Expiring", "Expired"),
                    rows
                );
            }
            case HELPDESK -> {
                var h = reportService.getHelpdeskReport(startDate, endDate, gran, departmentId, employeeId, principal);
                List<List<String>> rows = h.categoryBreakdown().stream()
                    .map(c -> List.of(c.categoryCode(), c.categoryName(), str(c.totalCount()), str(c.activeCount()), str(c.resolvedOrClosedCount()), str(c.breachedCount())))
                    .toList();
                yield new TabularExport(
                    "Helpdesk SLA & Support Report",
                    h.scopeMode().name(),
                    h.startDate() + " to " + h.endDate(),
                    h.metricDefinition(),
                    List.of("Tickets: " + h.totalAuthorizedTickets() + " | FR SLA: " + h.firstResponseCompliancePercentage() + "% | Res SLA: " + h.resolutionCompliancePercentage() + "% | CSAT: " + (h.averageSatisfactionRating() != null ? h.averageSatisfactionRating() : "N/A")),
                    List.of("Code", "Category", "Total", "Active", "Resolved", "Breached"),
                    rows
                );
            }
        };
    }

    private void appendRow(StringBuilder sb, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(csvCell(cells.get(i)));
        }
        sb.append('\n');
    }

    private String csvCell(String val) {
        String s = val == null ? "" : val;
        if (!s.isEmpty() && (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@")
            || s.startsWith("\t") || s.startsWith("\r"))) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private void drawTableRow(
        PDPageContentStream cs,
        PDType1Font font,
        float fontSize,
        float y,
        float colWidth,
        List<String> cells,
        boolean header
    ) throws IOException {
        if (header) {
            cs.setNonStrokingColor(new Color(226, 232, 240));
            cs.addRect(MARGIN, y - 4, CONTENT_WIDTH, 16);
            cs.fill();
        }
        cs.setNonStrokingColor(new Color(15, 23, 42));
        for (int i = 0; i < cells.size(); i++) {
            String cell = truncate(pdfSafe(cells.get(i)), Math.max(8, (int) (colWidth / 4.8f)));
            drawText(cs, font, fontSize, MARGIN + (i * colWidth) + 3, y, cell);
        }
    }

    private void drawText(PDPageContentStream cs, PDType1Font font, float size, float x, float y, String text) throws IOException {
        cs.beginText();
        cs.setFont(font, size);
        cs.newLineAtOffset(x, y);
        cs.showText(pdfSafe(text));
        cs.endText();
    }

    private static List<String> wrapLine(String text, int maxLen) {
        String clean = pdfSafe(text);
        List<String> out = new ArrayList<>();
        int idx = 0;
        while (idx < clean.length()) {
            int end = Math.min(clean.length(), idx + maxLen);
            if (end < clean.length() && clean.lastIndexOf(' ', end) > idx) {
                end = clean.lastIndexOf(' ', end);
            }
            out.add(clean.substring(idx, end).trim());
            idx = end;
        }
        return out;
    }

    private static String pdfSafe(String s) {
        if (s == null) return "";
        String normalized = s
            .replace("→", "->")
            .replace("—", "-")
            .replace("–", "-")
            .replace("★", "*")
            .replace("•", "*");
        StringBuilder sb = new StringBuilder(normalized.length());
        for (char c : normalized.toCharArray()) {
            if (c >= 32 && c <= 126) {
                sb.append(c);
            } else if (c == '\n' || c == '\r' || c == '\t') {
                sb.append(' ');
            }
        }
        return sb.toString();
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, Math.max(1, max - 3)) + "...";
    }

    private static String str(Object o) {
        return o != null ? String.valueOf(o) : "";
    }

    private record TabularExport(
        String title,
        String scopeLabel,
        String periodLabel,
        String definition,
        List<String> kpis,
        List<String> headers,
        List<List<String>> rows
    ) {
    }
}
