package com.hrmspro.modules.helpdesk.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.dto.CreateTicketRequest;
import com.hrmspro.modules.helpdesk.dto.HelpdeskReportResponses;
import com.hrmspro.modules.helpdesk.dto.HelpdeskSummaryResponse;
import com.hrmspro.modules.helpdesk.dto.SlaPolicyRequest;
import com.hrmspro.modules.helpdesk.dto.SlaPolicyResponse;
import com.hrmspro.modules.helpdesk.dto.SupportGroupRequest;
import com.hrmspro.modules.helpdesk.dto.SupportGroupResponse;
import com.hrmspro.modules.helpdesk.dto.TicketAttachmentResponse;
import com.hrmspro.modules.helpdesk.dto.TicketCategoryRequest;
import com.hrmspro.modules.helpdesk.dto.TicketCategoryResponse;
import com.hrmspro.modules.helpdesk.dto.TicketDetailResponse;
import com.hrmspro.modules.helpdesk.dto.TicketFeedbackResponse;
import com.hrmspro.modules.helpdesk.dto.TicketHistoryResponse;
import com.hrmspro.modules.helpdesk.dto.TicketMessageResponse;
import com.hrmspro.modules.helpdesk.dto.TicketMutationRequests;
import com.hrmspro.modules.helpdesk.dto.TicketResponse;
import com.hrmspro.modules.helpdesk.service.HelpdeskAccessService;
import com.hrmspro.modules.helpdesk.service.HelpdeskConfigService;
import com.hrmspro.modules.helpdesk.service.HelpdeskEscalationSchedulerService;
import com.hrmspro.modules.helpdesk.service.HelpdeskReportService;
import com.hrmspro.modules.helpdesk.service.HelpdeskTicketService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.List;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/helpdesk")
@SecurityRequirement(name = "bearerAuth")
public class HelpdeskController {

    private final HelpdeskConfigService configService;
    private final HelpdeskTicketService ticketService;
    private final HelpdeskReportService reportService;
    private final HelpdeskEscalationSchedulerService escalationService;
    private final HelpdeskAccessService accessService;

    public HelpdeskController(
        HelpdeskConfigService configService,
        HelpdeskTicketService ticketService,
        HelpdeskReportService reportService,
        HelpdeskEscalationSchedulerService escalationService,
        HelpdeskAccessService accessService
    ) {
        this.configService = configService;
        this.ticketService = ticketService;
        this.reportService = reportService;
        this.escalationService = escalationService;
        this.accessService = accessService;
    }

    // ---- Categories ----

    @GetMapping("/categories")
    @PreAuthorize("isAuthenticated()")
    public List<TicketCategoryResponse> listCategories(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return configService.listCategories(activeOnly);
    }

    @PostMapping("/categories")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<TicketCategoryResponse> createCategory(
        @Valid @RequestBody TicketCategoryRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(configService.createCategory(request, principal));
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public TicketCategoryResponse updateCategory(
        @PathVariable UUID id,
        @Valid @RequestBody TicketCategoryRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return configService.updateCategory(id, request, principal);
    }

    // ---- Support Groups ----

    @GetMapping("/groups")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<SupportGroupResponse> listGroups(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return configService.listSupportGroups(principal);
    }

    @PostMapping("/groups")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<SupportGroupResponse> createGroup(
        @Valid @RequestBody SupportGroupRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(configService.createSupportGroup(request, principal));
    }

    @GetMapping("/groups/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public SupportGroupResponse getGroup(@PathVariable UUID id, @AuthenticationPrincipal AuthUserPrincipal principal) {
        return configService.getSupportGroup(id, principal);
    }

    @PutMapping("/groups/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SupportGroupResponse updateGroup(
        @PathVariable UUID id,
        @Valid @RequestBody SupportGroupRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return configService.updateSupportGroup(id, request, principal);
    }

    // ---- SLA Policies ----

    @GetMapping("/sla-policies")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<SlaPolicyResponse> listSlaPolicies(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return configService.listSlaPolicies(principal);
    }

    @PostMapping("/sla-policies")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<SlaPolicyResponse> createSlaPolicy(
        @Valid @RequestBody SlaPolicyRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(configService.createSlaPolicy(request, principal));
    }

    @PutMapping("/sla-policies/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public SlaPolicyResponse updateSlaPolicy(
        @PathVariable UUID id,
        @Valid @RequestBody SlaPolicyRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return configService.updateSlaPolicy(id, request, principal);
    }

    // ---- Tickets ----

    @PostMapping("/tickets")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TicketResponse> createTicket(
        @Valid @RequestBody CreateTicketRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.createTicket(request, principal));
    }

    @GetMapping("/tickets")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<TicketResponse> listTickets(
        @RequestParam(required = false) String queue,
        @RequestParam(required = false) TicketStatus status,
        @RequestParam(required = false) TicketPriority priority,
        @RequestParam(required = false) UUID categoryId,
        @RequestParam(required = false) UUID groupId,
        @RequestParam(required = false) Boolean overdueOnly,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.listSupportQueue(queue, status, priority, categoryId, groupId, overdueOnly, search, page, size, principal);
    }

    @GetMapping("/tickets/my")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<TicketResponse> listMyTickets(
        @RequestParam(required = false) TicketStatus status,
        @RequestParam(required = false) TicketPriority priority,
        @RequestParam(required = false) UUID categoryId,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.listMyTickets(status, priority, categoryId, search, page, size, principal);
    }

    @GetMapping("/tickets/assigned-to-me")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<TicketResponse> listAssignedToMe(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.listAssignedToMe(page, size, principal);
    }

    @GetMapping("/tickets/{id}")
    @PreAuthorize("isAuthenticated()")
    public TicketDetailResponse getTicketDetail(@PathVariable UUID id, @AuthenticationPrincipal AuthUserPrincipal principal) {
        return ticketService.getTicketDetail(id, principal);
    }

    @PostMapping("/tickets/{id}/assign")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse assignTicket(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.AssignTicketRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.assignTicket(id, request, principal);
    }

    @PatchMapping("/tickets/{id}/priority")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse changePriority(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.ChangePriorityRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.changePriority(id, request, principal);
    }

    @PatchMapping("/tickets/{id}/status")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse changeStatus(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.ChangeStatusRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.changeStatus(id, request, principal);
    }

    @PostMapping("/tickets/{id}/resolve")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse resolveTicket(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.ResolveTicketRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.resolveTicket(id, request, principal);
    }

    @PostMapping("/tickets/{id}/close")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse closeTicket(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) TicketMutationRequests.ActionReasonRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.closeTicket(id, request, principal);
    }

    @PostMapping("/tickets/{id}/reopen")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse reopenTicket(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.ActionReasonRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.reopenTicket(id, request, principal);
    }

    @PostMapping("/tickets/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public TicketResponse cancelTicket(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.ActionReasonRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.cancelTicket(id, request, principal);
    }

    // ---- Conversations ----

    @GetMapping("/tickets/{id}/messages")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<TicketMessageResponse> getMessages(
        @PathVariable UUID id,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.getMessages(id, page, size, principal);
    }

    @PostMapping("/tickets/{id}/messages")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TicketMessageResponse> postReply(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.PostMessageRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.postParticipantReply(id, request, principal));
    }

    @PostMapping("/tickets/{id}/internal-notes")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TicketMessageResponse> postInternalNote(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.PostMessageRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.postInternalNote(id, request, principal));
    }

    // ---- Attachments ----

    @PostMapping(value = "/tickets/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TicketAttachmentResponse> uploadAttachment(
        @PathVariable UUID id,
        @RequestParam(required = false) UUID messageId,
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.uploadAttachment(id, messageId, file, principal));
    }

    @GetMapping("/tickets/{id}/attachments")
    @PreAuthorize("isAuthenticated()")
    public List<TicketAttachmentResponse> listAttachments(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.listAttachments(id, principal);
    }

    @GetMapping("/tickets/{id}/attachments/{attachmentId}/download")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> downloadAttachment(
        @PathVariable UUID id,
        @PathVariable UUID attachmentId,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        HelpdeskTicketService.AttachmentDownloadPayload payload = ticketService.downloadAttachment(id, attachmentId, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(payload.contentType()));
        headers.setContentLength(payload.fileSize());
        headers.setContentDisposition(ContentDisposition.attachment().filename(payload.fileName()).build());
        headers.setCacheControl(CacheControl.noStore().mustRevalidate());
        headers.setPragma("no-cache");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'none'; sandbox");
        return ResponseEntity.ok().headers(headers).body(payload.resource());
    }

    // ---- History & Feedback ----

    @GetMapping("/tickets/{id}/history")
    @PreAuthorize("isAuthenticated()")
    public List<TicketHistoryResponse> getTicketHistory(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ticketService.getTicketHistory(id, principal);
    }

    @PostMapping("/tickets/{id}/feedback")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<TicketFeedbackResponse> submitFeedback(
        @PathVariable UUID id,
        @Valid @RequestBody TicketMutationRequests.SubmitFeedbackRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.submitFeedback(id, request, principal));
    }

    @GetMapping("/tickets/{id}/feedback")
    @PreAuthorize("isAuthenticated()")
    public TicketFeedbackResponse getFeedback(@PathVariable UUID id, @AuthenticationPrincipal AuthUserPrincipal principal) {
        return ticketService.getFeedback(id, principal);
    }

    // ---- Summary, Reports & Escalations ----

    @GetMapping("/summary")
    @PreAuthorize("isAuthenticated()")
    public HelpdeskSummaryResponse getSummary(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return reportService.getSummary(principal);
    }

    @GetMapping("/reports/status")
    @PreAuthorize("isAuthenticated()")
    public HelpdeskReportResponses.StatusReportResponse getStatusReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getStatusReport(startDate, endDate, principal);
    }

    @GetMapping("/reports/category")
    @PreAuthorize("isAuthenticated()")
    public List<HelpdeskReportResponses.CategoryReportItem> getCategoryReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getCategoryReport(startDate, endDate, principal);
    }

    @GetMapping("/reports/sla")
    @PreAuthorize("isAuthenticated()")
    public HelpdeskReportResponses.SlaReportResponse getSlaReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getSlaReport(startDate, endDate, principal);
    }

    @GetMapping("/reports/agent-performance")
    @PreAuthorize("isAuthenticated()")
    public List<HelpdeskReportResponses.AgentPerformanceItem> getAgentPerformance(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getAgentPerformance(startDate, endDate, principal);
    }

    @GetMapping("/reports/satisfaction")
    @PreAuthorize("isAuthenticated()")
    public HelpdeskReportResponses.SatisfactionReportResponse getSatisfactionReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return reportService.getSatisfactionReport(startDate, endDate, principal);
    }

    @GetMapping("/reports/export-csv")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> exportCsv(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        byte[] csv = reportService.exportReportCsv(startDate, endDate, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("helpdesk-tickets-report.csv").build());
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(csv);
    }

    @PostMapping("/escalations/run")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public HelpdeskEscalationSchedulerService.EscalationSweepSummary runEscalationsNow() {
        return escalationService.processSlaAndEscalations(OffsetDateTime.now());
    }

    @GetMapping("/my/support-access")
    @PreAuthorize("isAuthenticated()")
    public SupportAccessStatusResponse getMySupportAccess(@AuthenticationPrincipal AuthUserPrincipal principal) {
        var emp = accessService.resolveCurrentEmployee(principal);
        var groupIds = accessService.resolveEmployeeGroupIds(emp);
        boolean isAdmin = accessService.isAdmin(principal.getUser().getRole());
        return new SupportAccessStatusResponse(isAdmin || !groupIds.isEmpty(), isAdmin, groupIds.size());
    }

    public record SupportAccessStatusResponse(
        boolean supportAgent,
        boolean admin,
        int activeGroupCount
    ) {
    }
}
