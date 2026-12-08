package com.hrmspro.modules.recruitment.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.recruitment.domain.CandidateSource;
import com.hrmspro.modules.recruitment.domain.InterviewStatus;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.dto.CancelInterviewRequest;
import com.hrmspro.modules.recruitment.dto.CandidateRequest;
import com.hrmspro.modules.recruitment.dto.CandidateResponse;
import com.hrmspro.modules.recruitment.dto.ChangeStageRequest;
import com.hrmspro.modules.recruitment.dto.CreateApplicationRequest;
import com.hrmspro.modules.recruitment.dto.HireCandidateRequest;
import com.hrmspro.modules.recruitment.dto.HireCandidateResponse;
import com.hrmspro.modules.recruitment.dto.HiringReportResponse;
import com.hrmspro.modules.recruitment.dto.InterviewFeedbackResponse;
import com.hrmspro.modules.recruitment.dto.InterviewResponse;
import com.hrmspro.modules.recruitment.dto.JobApplicationResponse;
import com.hrmspro.modules.recruitment.dto.JobOfferRequest;
import com.hrmspro.modules.recruitment.dto.JobOfferResponse;
import com.hrmspro.modules.recruitment.dto.JobOpeningRequest;
import com.hrmspro.modules.recruitment.dto.JobOpeningResponse;
import com.hrmspro.modules.recruitment.dto.JobOpeningStatusRequest;
import com.hrmspro.modules.recruitment.dto.OfferActionRequest;
import com.hrmspro.modules.recruitment.dto.PipelineReportResponse;
import com.hrmspro.modules.recruitment.dto.RecruitmentStageHistoryResponse;
import com.hrmspro.modules.recruitment.dto.RecruitmentSummaryResponse;
import com.hrmspro.modules.recruitment.dto.ScheduleInterviewRequest;
import com.hrmspro.modules.recruitment.dto.SourcePerformanceItem;
import com.hrmspro.modules.recruitment.dto.SubmitFeedbackRequest;
import com.hrmspro.modules.recruitment.dto.UpdateInterviewRequest;
import com.hrmspro.modules.recruitment.service.RecruitmentAnalyticsService;
import com.hrmspro.modules.recruitment.service.RecruitmentJobService;
import com.hrmspro.modules.recruitment.service.RecruitmentOfferConversionService;
import com.hrmspro.modules.recruitment.service.RecruitmentWorkflowService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/api/v1/recruitment")
@SecurityRequirement(name = "bearerAuth")
public class RecruitmentController {

    private final RecruitmentJobService jobService;
    private final RecruitmentWorkflowService workflowService;
    private final RecruitmentOfferConversionService offerConversionService;
    private final RecruitmentAnalyticsService analyticsService;

    public RecruitmentController(
        RecruitmentJobService jobService,
        RecruitmentWorkflowService workflowService,
        RecruitmentOfferConversionService offerConversionService,
        RecruitmentAnalyticsService analyticsService
    ) {
        this.jobService = jobService;
        this.workflowService = workflowService;
        this.offerConversionService = offerConversionService;
        this.analyticsService = analyticsService;
    }

    // ---- Job Openings ----

    @PostMapping("/jobs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<JobOpeningResponse> createJob(
        @Valid @RequestBody JobOpeningRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createJob(request, principal));
    }

    @GetMapping("/jobs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<JobOpeningResponse> listJobs(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) JobStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.listJobs(search, departmentId, status, page, size, principal);
    }

    @GetMapping("/jobs/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public JobOpeningResponse getJob(@PathVariable UUID id, @AuthenticationPrincipal AuthUserPrincipal principal) {
        return jobService.getJob(id, principal);
    }

    @PutMapping("/jobs/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOpeningResponse updateJob(
        @PathVariable UUID id,
        @Valid @RequestBody JobOpeningRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.updateJob(id, request, principal);
    }

    @PatchMapping("/jobs/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOpeningResponse updateJobStatus(
        @PathVariable UUID id,
        @Valid @RequestBody JobOpeningStatusRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.updateJobStatus(id, request, principal);
    }

    @GetMapping("/jobs/{id}/applications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<JobApplicationResponse> listJobApplications(
        @PathVariable UUID id,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.listJobApplications(id, page, size, principal);
    }

    // ---- Candidates & Resumes ----

    @PostMapping("/candidates")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<CandidateResponse> createCandidate(
        @Valid @RequestBody CandidateRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createCandidate(request, principal));
    }

    @GetMapping("/candidates")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PageResponse<CandidateResponse> listCandidates(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String skill,
        @RequestParam(required = false) BigDecimal minExperience,
        @RequestParam(required = false) CandidateSource source,
        @RequestParam(defaultValue = "false") boolean includeArchived,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "desc") String sortDir,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.listCandidates(
            search, skill, minExperience, source, includeArchived, page, size, sortBy, sortDir, principal
        );
    }

    @GetMapping("/candidates/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public CandidateResponse getCandidate(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.getCandidate(id, principal);
    }

    @PutMapping("/candidates/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public CandidateResponse updateCandidate(
        @PathVariable UUID id,
        @Valid @RequestBody CandidateRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.updateCandidate(id, request, principal);
    }

    @PostMapping("/candidates/{id}/archive")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public CandidateResponse archiveCandidate(
        @PathVariable UUID id,
        @Valid @RequestBody OfferActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.archiveCandidate(id, request.notes(), principal);
    }

    @PostMapping(value = "/candidates/{id}/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public CandidateResponse uploadResume(
        @PathVariable UUID id,
        @RequestParam("file") MultipartFile file,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.uploadResume(id, file, principal);
    }

    @GetMapping("/candidates/{id}/resume")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public ResponseEntity<byte[]> downloadResume(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        RecruitmentJobService.ResumeDownload file = jobService.downloadResume(id, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(file.contentType()));
        headers.setContentDisposition(ContentDisposition.attachment().filename(file.filename()).build());
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(file.bytes());
    }

    @GetMapping("/candidates/{id}/applications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<JobApplicationResponse> listCandidateApplications(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return jobService.listCandidateApplications(id, principal);
    }

    // ---- Applications & Pipeline ----

    @PostMapping("/applications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<JobApplicationResponse> createApplication(
        @Valid @RequestBody CreateApplicationRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowService.createApplication(request, principal));
    }

    @GetMapping("/applications")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<JobApplicationResponse> listApplications(
        @RequestParam(required = false) UUID jobOpeningId,
        @RequestParam(required = false) RecruitmentStage stage,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.listApplications(jobOpeningId, stage, search, page, size, principal);
    }

    @GetMapping("/applications/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public JobApplicationResponse getApplication(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.getApplication(id, principal);
    }

    @PatchMapping("/applications/{id}/stage")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public JobApplicationResponse changeStage(
        @PathVariable UUID id,
        @Valid @RequestBody ChangeStageRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.changeStage(id, request, principal);
    }

    @GetMapping("/applications/{id}/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public List<RecruitmentStageHistoryResponse> getApplicationHistory(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.getApplicationHistory(id, principal);
    }

    @PostMapping("/applications/{id}/hire")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public HireCandidateResponse convertToEmployee(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) HireCandidateRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.convertCandidateToEmployee(id, request, principal);
    }

    // ---- Interviews & Feedback ----

    @PostMapping("/interviews")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<InterviewResponse> scheduleInterview(
        @Valid @RequestBody ScheduleInterviewRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowService.scheduleInterview(request, principal));
    }

    @GetMapping("/interviews")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<InterviewResponse> listInterviews(
        @RequestParam(required = false) UUID applicationId,
        @RequestParam(required = false) InterviewStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.listInterviews(applicationId, status, page, size, principal);
    }

    @GetMapping("/interviews/my")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<InterviewResponse> listMyInterviews(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.listMyInterviews(page, size, principal);
    }

    @GetMapping("/interviews/{id}")
    @PreAuthorize("isAuthenticated()")
    public InterviewResponse getInterview(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.getInterview(id, principal);
    }

    @PutMapping("/interviews/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public InterviewResponse updateOrRescheduleInterview(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateInterviewRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.updateOrRescheduleInterview(id, request, principal);
    }

    @PostMapping("/interviews/{id}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public InterviewResponse cancelInterview(
        @PathVariable UUID id,
        @Valid @RequestBody CancelInterviewRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.cancelInterview(id, request, principal);
    }

    @PostMapping("/interviews/{id}/feedback")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<InterviewFeedbackResponse> submitFeedback(
        @PathVariable UUID id,
        @Valid @RequestBody SubmitFeedbackRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(workflowService.submitFeedback(id, request, principal));
    }

    @GetMapping("/interviews/{id}/feedback")
    @PreAuthorize("isAuthenticated()")
    public List<InterviewFeedbackResponse> listFeedback(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return workflowService.listFeedback(id, principal);
    }

    // ---- Offers ----

    @PostMapping("/offers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<JobOfferResponse> createDraftOffer(
        @Valid @RequestBody JobOfferRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(offerConversionService.createDraftOffer(request, principal));
    }

    @GetMapping("/offers")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<JobOfferResponse> listOffers(
        @RequestParam(required = false) OfferStatus status,
        @RequestParam(required = false) UUID applicationId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.listOffers(status, applicationId, page, size, principal);
    }

    @GetMapping("/offers/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public JobOfferResponse getOffer(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.getOffer(id, principal);
    }

    @PutMapping("/offers/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOfferResponse updateDraftOffer(
        @PathVariable UUID id,
        @Valid @RequestBody JobOfferRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.updateDraftOffer(id, request, principal);
    }

    @PostMapping("/offers/{id}/submit")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOfferResponse submitOffer(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.submitForApproval(id, principal);
    }

    @PostMapping("/offers/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOfferResponse approveOffer(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) OfferActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.approveOffer(id, request, principal);
    }

    @PostMapping("/offers/{id}/release")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOfferResponse releaseOffer(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) OfferActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.releaseOffer(id, request, principal);
    }

    @PostMapping("/offers/{id}/accept")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOfferResponse acceptOffer(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) OfferActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.acceptOffer(id, request, principal);
    }

    @PostMapping("/offers/{id}/decline")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOfferResponse declineOffer(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) OfferActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.declineOffer(id, request, principal);
    }

    @PostMapping("/offers/{id}/withdraw")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public JobOfferResponse withdrawOffer(
        @PathVariable UUID id,
        @Valid @RequestBody OfferActionRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return offerConversionService.withdrawOffer(id, request, principal);
    }

    @GetMapping("/offers/{id}/download")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public ResponseEntity<byte[]> downloadOfferPdf(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        RecruitmentOfferConversionService.OfferPdfDownload file = offerConversionService.downloadOfferPdf(id, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename(file.filename()).build());
        headers.set("X-Content-Type-Options", "nosniff");
        return ResponseEntity.ok().headers(headers).body(file.bytes());
    }

    // ---- Summary & Analytics Reports ----

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public RecruitmentSummaryResponse getSummary(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return analyticsService.getSummary(principal);
    }

    @GetMapping("/reports/pipeline")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PipelineReportResponse getPipelineReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return analyticsService.getPipelineReport(startDate, endDate, principal);
    }

    @GetMapping("/reports/hiring")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public HiringReportResponse getHiringReport(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return analyticsService.getHiringReport(startDate, endDate, principal);
    }

    @GetMapping("/reports/source-performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<SourcePerformanceItem> getSourcePerformance(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return analyticsService.getSourcePerformance(principal);
    }

    @GetMapping("/reports/export-csv")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<byte[]> exportCsv(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        byte[] csv = analyticsService.exportPipelineCsv(startDate, endDate, principal);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(ContentDisposition.attachment().filename("recruitment-pipeline-report.csv").build());
        return ResponseEntity.ok().headers(headers).body(csv);
    }
}
