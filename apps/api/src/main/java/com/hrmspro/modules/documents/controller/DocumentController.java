package com.hrmspro.modules.documents.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.domain.DocumentVisibility;
import com.hrmspro.modules.documents.dto.AcknowledgmentReportItemResponse;
import com.hrmspro.modules.documents.dto.ComplianceReportResponse;
import com.hrmspro.modules.documents.dto.DocumentAcknowledgmentResponse;
import com.hrmspro.modules.documents.dto.DocumentActionRequest;
import com.hrmspro.modules.documents.dto.DocumentAuditLogResponse;
import com.hrmspro.modules.documents.dto.DocumentDetailResponse;
import com.hrmspro.modules.documents.dto.DocumentResponse;
import com.hrmspro.modules.documents.dto.DocumentSummaryResponse;
import com.hrmspro.modules.documents.dto.DocumentUpdateRequest;
import com.hrmspro.modules.documents.dto.DocumentVersionResponse;
import com.hrmspro.modules.documents.dto.EmployeeDocumentsOverviewResponse;
import com.hrmspro.modules.documents.dto.ExpiryReportResponse;
import com.hrmspro.modules.documents.service.DocumentExpirySchedulerService;
import com.hrmspro.modules.documents.service.DocumentReportService;
import com.hrmspro.modules.documents.service.DocumentService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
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
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/documents")
@SecurityRequirement(name = "bearerAuth")
public class DocumentController {

    private static final Set<String> SAFE_INLINE_MIMES = Set.of("application/pdf", "image/jpeg", "image/png");

    private final DocumentService documentService;
    private final DocumentReportService reportService;
    private final DocumentExpirySchedulerService expirySchedulerService;

    public DocumentController(
        DocumentService documentService,
        DocumentReportService reportService,
        DocumentExpirySchedulerService expirySchedulerService
    ) {
        this.documentService = documentService;
        this.reportService = reportService;
        this.expirySchedulerService = expirySchedulerService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<DocumentResponse> uploadDocument(
        @RequestParam(required = false) UUID employeeId,
        @RequestParam UUID categoryId,
        @RequestParam String title,
        @RequestParam(required = false) String description,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
        @RequestParam(required = false) DocumentVisibility visibility,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            documentService.uploadEmployeeOrGeneralDocument(
                employeeId, categoryId, title, description, issueDate, expiryDate, visibility, departmentId, file, principal
            )
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PageResponse<DocumentResponse> listDocuments(
        @RequestParam(required = false) UUID employeeId,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID categoryId,
        @RequestParam(required = false) CategoryType categoryType,
        @RequestParam(required = false) DocumentStatus status,
        @RequestParam(required = false) Boolean expiringWithinDays30,
        @RequestParam(defaultValue = "false") Boolean includeArchived,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.listDocuments(
            employeeId, departmentId, categoryId, categoryType, status, expiringWithinDays30, includeArchived, search, page, size, principal
        );
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public List<DocumentResponse> listMyDocuments(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return documentService.listMyDocuments(principal);
    }

    @PostMapping(value = "/my/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DocumentResponse> uploadMyDocument(
        @RequestParam UUID categoryId,
        @RequestParam String title,
        @RequestParam(required = false) String description,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            documentService.uploadMyDocument(categoryId, title, description, issueDate, expiryDate, file, principal)
        );
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("isAuthenticated()")
    public EmployeeDocumentsOverviewResponse getEmployeeDocuments(
        @PathVariable UUID employeeId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.getEmployeeOverview(employeeId, principal);
    }

    @GetMapping("/company")
    @PreAuthorize("isAuthenticated()")
    public List<DocumentResponse> listCompanyDocuments(
        @RequestParam(required = false) UUID categoryId,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "false") boolean includeAll,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.listCompanyLibrary(categoryId, search, includeAll, principal);
    }

    @PostMapping(value = "/company", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<DocumentResponse> uploadCompanyDocument(
        @RequestParam UUID categoryId,
        @RequestParam String title,
        @RequestParam(required = false) String description,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryDate,
        @RequestParam(required = false) DocumentVisibility visibility,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(defaultValue = "false") boolean requiresAcknowledgment,
        @RequestParam(defaultValue = "false") boolean publishImmediately,
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            documentService.uploadCompanyDocument(
                categoryId, title, description, issueDate, expiryDate, visibility, departmentId,
                requiresAcknowledgment, publishImmediately, file, principal
            )
        );
    }

    @GetMapping("/summary")
    @PreAuthorize("isAuthenticated()")
    public DocumentSummaryResponse getSummary(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return reportService.getSummary(principal);
    }

    @GetMapping("/reports/expiry")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ExpiryReportResponse getExpiryReport(
        @RequestParam(defaultValue = "60") int daysWindow,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getExpiryReport(daysWindow, principal);
    }

    @GetMapping("/reports/compliance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ComplianceReportResponse getComplianceReport(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return reportService.getComplianceReport(principal);
    }

    @GetMapping("/reports/compliance/export-csv")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<byte[]> exportComplianceCsv(@AuthenticationPrincipal AuthUserPrincipal principal) {
        byte[] csv = reportService.exportComplianceCsv(principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("document-compliance-report.csv").build());
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(csv);
    }

    @GetMapping("/reports/acknowledgments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<AcknowledgmentReportItemResponse> getAcknowledgmentReport(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return reportService.getAcknowledgmentReport(principal);
    }

    @PostMapping("/reports/run-expiry-check")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentExpirySchedulerService.ReminderRunSummary runExpiryCheckNow() {
        return expirySchedulerService.processRemindersAndExpirations(documentService.businessToday());
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public DocumentDetailResponse getDocumentDetail(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.getDocumentDetail(id, principal);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentResponse updateDocumentMetadata(
        @PathVariable UUID id,
        @Valid @RequestBody DocumentUpdateRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.updateMetadata(id, request, principal);
    }

    @GetMapping("/{id}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadCurrentVersion(
        @PathVariable UUID id,
        @RequestParam(defaultValue = "false") boolean inline,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        DocumentService.DocumentDownloadPayload payload = documentService.downloadCurrentVersion(id, principal);
        return buildSafeFileResponse(payload, inline);
    }

    @PostMapping(value = "/{id}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DocumentVersionResponse> addVersion(
        @PathVariable UUID id,
        @RequestParam(required = false) String changeReason,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newExpiryDate,
        @RequestParam(defaultValue = "false") boolean requireNewAcknowledgment,
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            documentService.addVersion(id, changeReason, newExpiryDate, requireNewAcknowledgment, file, principal)
        );
    }

    @GetMapping("/{id}/versions")
    @PreAuthorize("isAuthenticated()")
    public List<DocumentVersionResponse> listVersions(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.listVersions(id, principal);
    }

    @GetMapping("/{id}/versions/{versionId}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadSpecificVersion(
        @PathVariable UUID id,
        @PathVariable UUID versionId,
        @RequestParam(defaultValue = "false") boolean inline,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        DocumentService.DocumentDownloadPayload payload = documentService.downloadSpecificVersion(id, versionId, principal);
        return buildSafeFileResponse(payload, inline);
    }

    @PostMapping("/{id}/verify")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentResponse verifyDocument(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) DocumentActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.verifyDocument(id, request, principal);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentResponse rejectDocument(
        @PathVariable UUID id,
        @Valid @RequestBody DocumentActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.rejectDocument(id, request, principal);
    }

    @PostMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentResponse archiveDocument(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) DocumentActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.archiveDocument(id, request, principal);
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentResponse restoreDocument(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) DocumentActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.restoreDocument(id, request, principal);
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DocumentResponse publishDocument(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) DocumentActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.publishCompanyDocument(id, request, principal);
    }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<DocumentAcknowledgmentResponse> acknowledgeDocument(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(documentService.acknowledgeDocument(id, principal));
    }

    @GetMapping("/{id}/acknowledgments")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<DocumentAcknowledgmentResponse> listAcknowledgments(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.listAcknowledgments(id, principal);
    }

    @GetMapping("/{id}/audit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<DocumentAuditLogResponse> getAuditLogs(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return documentService.getAuditLogs(id, principal);
    }

    private ResponseEntity<Resource> buildSafeFileResponse(DocumentService.DocumentDownloadPayload payload, boolean inlineRequested) {
        boolean allowInline = inlineRequested && SAFE_INLINE_MIMES.contains(payload.contentType());
        ContentDisposition disposition = allowInline
            ? ContentDisposition.inline().filename(payload.fileName()).build()
            : ContentDisposition.attachment().filename(payload.fileName()).build();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(payload.contentType()));
        headers.setContentLength(payload.fileSize());
        headers.setContentDisposition(disposition);
        headers.setCacheControl(CacheControl.noStore().mustRevalidate());
        headers.setPragma("no-cache");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'none'; sandbox");

        return ResponseEntity.ok().headers(headers).body(payload.resource());
    }
}
