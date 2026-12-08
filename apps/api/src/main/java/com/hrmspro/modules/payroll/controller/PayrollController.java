package com.hrmspro.modules.payroll.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.payroll.domain.PayrollRecordStatus;
import com.hrmspro.modules.payroll.dto.AssignEmployeeSalaryRequest;
import com.hrmspro.modules.payroll.dto.DepartmentPayrollReportItem;
import com.hrmspro.modules.payroll.dto.EmployeeCompensationOverviewResponse;
import com.hrmspro.modules.payroll.dto.EmployeeSalaryResponse;
import com.hrmspro.modules.payroll.dto.InitiatePayrollRunRequest;
import com.hrmspro.modules.payroll.dto.MonthlyPayrollReportItem;
import com.hrmspro.modules.payroll.dto.PayrollActionRequest;
import com.hrmspro.modules.payroll.dto.PayrollAdjustmentRequest;
import com.hrmspro.modules.payroll.dto.PayrollPolicyResponse;
import com.hrmspro.modules.payroll.dto.PayrollRecordDetailResponse;
import com.hrmspro.modules.payroll.dto.PayrollRecordResponse;
import com.hrmspro.modules.payroll.dto.PayrollRunResponse;
import com.hrmspro.modules.payroll.dto.PayrollSummaryReportResponse;
import com.hrmspro.modules.payroll.dto.PayslipDetailResponse;
import com.hrmspro.modules.payroll.dto.PayslipResponse;
import com.hrmspro.modules.payroll.dto.SalaryComponentRequest;
import com.hrmspro.modules.payroll.dto.SalaryComponentResponse;
import com.hrmspro.modules.payroll.dto.SalaryStructureRequest;
import com.hrmspro.modules.payroll.dto.SalaryStructureResponse;
import com.hrmspro.modules.payroll.dto.StructurePreviewRequest;
import com.hrmspro.modules.payroll.dto.StructurePreviewResponse;
import com.hrmspro.modules.payroll.dto.UpdatePayrollPolicyRequest;
import com.hrmspro.modules.payroll.service.PayrollService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payroll")
@SecurityRequirement(name = "bearerAuth")
public class PayrollController {

    private final PayrollService payrollService;

    public PayrollController(PayrollService payrollService) {
        this.payrollService = payrollService;
    }

    @GetMapping("/policy")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PayrollPolicyResponse getPolicy() {
        return payrollService.getPolicy();
    }

    @PutMapping("/policy")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PayrollPolicyResponse updatePolicy(
        @Valid @RequestBody UpdatePayrollPolicyRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return payrollService.updatePolicy(request, principal);
    }

    @GetMapping("/components")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<SalaryComponentResponse> listComponents() {
        return payrollService.listComponents();
    }

    @PostMapping("/components")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<SalaryComponentResponse> createComponent(@Valid @RequestBody SalaryComponentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.createComponent(request));
    }

    @PutMapping("/components/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SalaryComponentResponse updateComponent(
        @PathVariable UUID id,
        @Valid @RequestBody SalaryComponentRequest request
    ) {
        return payrollService.updateComponent(id, request);
    }

    @GetMapping("/structures")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<SalaryStructureResponse> listStructures() {
        return payrollService.listStructures();
    }

    @GetMapping("/structures/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SalaryStructureResponse getStructure(@PathVariable UUID id) {
        return payrollService.getStructure(id);
    }

    @PostMapping("/structures")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<SalaryStructureResponse> createStructure(
        @Valid @RequestBody SalaryStructureRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.createStructure(request, principal));
    }

    @PutMapping("/structures/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SalaryStructureResponse updateStructure(
        @PathVariable UUID id,
        @Valid @RequestBody SalaryStructureRequest request
    ) {
        return payrollService.updateStructure(id, request);
    }

    @PostMapping("/structures/{id}/preview")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public StructurePreviewResponse previewStructure(
        @PathVariable UUID id,
        @Valid @RequestBody StructurePreviewRequest request
    ) {
        return payrollService.previewStructure(id, request);
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<EmployeeSalaryResponse> listEmployeeSalaries(
        @RequestParam(defaultValue = "true") boolean activeOnly
    ) {
        return payrollService.listEmployeeSalaries(activeOnly);
    }

    @GetMapping("/employees/{employeeId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public EmployeeCompensationOverviewResponse getEmployeeCompensation(@PathVariable UUID employeeId) {
        return payrollService.getEmployeeCompensation(employeeId);
    }

    @PostMapping("/employees/{employeeId}/salaries")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<EmployeeSalaryResponse> assignEmployeeSalary(
        @PathVariable UUID employeeId,
        @Valid @RequestBody AssignEmployeeSalaryRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(payrollService.assignEmployeeSalary(employeeId, request, principal));
    }

    @GetMapping("/runs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<PayrollRunResponse> listRuns() {
        return payrollService.listRuns();
    }

    @PostMapping("/runs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<PayrollRunResponse> initiateRun(
        @Valid @RequestBody InitiatePayrollRunRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payrollService.initiateRun(request, principal));
    }

    @GetMapping("/runs/{runId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PayrollRunResponse getRun(@PathVariable UUID runId) {
        return payrollService.getRun(runId);
    }

    @PostMapping("/runs/{runId}/recalculate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PayrollRunResponse recalculateRun(
        @PathVariable UUID runId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return payrollService.recalculateRun(runId, principal);
    }

    @PostMapping("/runs/{runId}/approve")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PayrollRunResponse approveRun(
        @PathVariable UUID runId,
        @Valid @RequestBody(required = false) PayrollActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return payrollService.approveRun(runId, request, principal);
    }

    @PostMapping("/runs/{runId}/finalize")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PayrollRunResponse finalizeRun(
        @PathVariable UUID runId,
        @Valid @RequestBody(required = false) PayrollActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return payrollService.finalizeRun(runId, request, principal);
    }

    @PostMapping("/runs/{runId}/publish-payslips")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public PayrollRunResponse publishRunPayslips(
        @PathVariable UUID runId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return payrollService.publishRunPayslips(runId, principal);
    }

    @PostMapping("/runs/{runId}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PayrollRunResponse cancelRun(
        @PathVariable UUID runId,
        @Valid @RequestBody(required = false) PayrollActionRequest request
    ) {
        return payrollService.cancelRun(runId, request);
    }

    @GetMapping("/runs/{runId}/records")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PageResponse<PayrollRecordResponse> listRunRecords(
        @PathVariable UUID runId,
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) PayrollRecordStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return payrollService.listRunRecords(runId, search, departmentId, status, page, size);
    }

    @GetMapping("/records/{recordId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PayrollRecordDetailResponse getRecordDetail(@PathVariable UUID recordId) {
        return payrollService.getRecordDetail(recordId);
    }

    @PostMapping("/records/{recordId}/adjustments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<PayrollRecordDetailResponse> addAdjustment(
        @PathVariable UUID recordId,
        @Valid @RequestBody PayrollAdjustmentRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(payrollService.addAdjustment(recordId, request, principal));
    }

    @GetMapping("/runs/{runId}/payslips")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<PayslipResponse> listRunPayslips(@PathVariable UUID runId) {
        return payrollService.listRunPayslips(runId);
    }

    @GetMapping("/payslips/{payslipId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PayslipDetailResponse getAdminPayslipDetail(@PathVariable UUID payslipId) {
        return payrollService.getAdminPayslipDetail(payslipId);
    }

    @GetMapping("/payslips/{payslipId}/pdf")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<byte[]> downloadAdminPayslipPdf(@PathVariable UUID payslipId) {
        PayrollService.PayslipDownload file = payrollService.downloadAdminPayslipPdf(payslipId);
        return pdfResponse(file);
    }

    @GetMapping("/my/payslips")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<PayslipResponse> listMyPayslips(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "12") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return payrollService.listMyPayslips(principal, page, size);
    }

    @GetMapping("/my/payslips/{payslipId}")
    @PreAuthorize("isAuthenticated()")
    public PayslipDetailResponse getMyPayslipDetail(
        @PathVariable UUID payslipId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return payrollService.getMyPayslipDetail(payslipId, principal);
    }

    @GetMapping("/my/payslips/{payslipId}/pdf")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> downloadMyPayslipPdf(
        @PathVariable UUID payslipId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        PayrollService.PayslipDownload file = payrollService.downloadMyPayslipPdf(payslipId, principal);
        return pdfResponse(file);
    }

    @GetMapping("/reports/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PayrollSummaryReportResponse getSummaryReport(@RequestParam UUID runId) {
        return payrollService.getRunSummaryReport(runId);
    }

    @GetMapping("/reports/department-wise")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<DepartmentPayrollReportItem> getDepartmentReport(@RequestParam UUID runId) {
        return payrollService.getDepartmentReport(runId);
    }

    @GetMapping("/reports/monthly")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<MonthlyPayrollReportItem> getMonthlyTrendReport() {
        return payrollService.getMonthlyTrendReport();
    }

    @GetMapping("/reports/export-csv")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<byte[]> exportCsv(@RequestParam UUID runId) {
        byte[] csv = payrollService.exportRunCsv(runId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("payroll-run-" + runId + ".csv").build());
        return ResponseEntity.ok().headers(headers).body(csv);
    }

    private ResponseEntity<byte[]> pdfResponse(PayrollService.PayslipDownload file) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(file.filename()).build());
        return ResponseEntity.ok().headers(headers).body(file.bytes());
    }
}
