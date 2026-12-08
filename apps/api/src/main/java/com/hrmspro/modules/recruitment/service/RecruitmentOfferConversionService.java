package com.hrmspro.modules.recruitment.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.dto.CreateEmployeeRequest;
import com.hrmspro.modules.employee.dto.EmployeeResponse;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.employee.service.EmployeeService;
import com.hrmspro.modules.payroll.dto.AssignEmployeeSalaryRequest;
import com.hrmspro.modules.payroll.dto.EmployeeSalaryResponse;
import com.hrmspro.modules.payroll.service.PayrollService;
import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.dto.HireCandidateRequest;
import com.hrmspro.modules.recruitment.dto.HireCandidateResponse;
import com.hrmspro.modules.recruitment.dto.JobOfferRequest;
import com.hrmspro.modules.recruitment.dto.JobOfferResponse;
import com.hrmspro.modules.recruitment.dto.OfferActionRequest;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.RecruitmentLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecruitmentOfferConversionService {

    private static final EnumSet<RecruitmentStage> OFFER_ELIGIBLE_STAGES = EnumSet.of(
        RecruitmentStage.SHORTLISTED,
        RecruitmentStage.INTERVIEW_SCHEDULED,
        RecruitmentStage.INTERVIEW_IN_PROGRESS,
        RecruitmentStage.SELECTED,
        RecruitmentStage.OFFER_DECLINED
    );

    private static final EnumSet<OfferStatus> ACTIVE_CONFLICTING_OFFERS = EnumSet.of(
        OfferStatus.DRAFT,
        OfferStatus.PENDING_APPROVAL,
        OfferStatus.APPROVED,
        OfferStatus.RELEASED,
        OfferStatus.ACCEPTED
    );

    private static final EnumSet<OfferStatus> DOWNLOADABLE_OFFER_STATUSES = EnumSet.of(
        OfferStatus.APPROVED,
        OfferStatus.RELEASED,
        OfferStatus.ACCEPTED
    );

    private final JobOfferRepository offerRepository;
    private final JobApplicationRepository applicationRepository;
    private final JobOpeningRepository jobRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final EmployeeService employeeService;
    private final ObjectProvider<PayrollService> payrollServiceProvider;
    private final RecruitmentWorkflowService workflowService;
    private final OfferLetterPdfService offerLetterPdfService;
    private final RecruitmentMapper mapper;
    private final RecruitmentProperties properties;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public RecruitmentOfferConversionService(
        JobOfferRepository offerRepository,
        JobApplicationRepository applicationRepository,
        JobOpeningRepository jobRepository,
        DepartmentRepository departmentRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        EmployeeService employeeService,
        ObjectProvider<PayrollService> payrollServiceProvider,
        RecruitmentWorkflowService workflowService,
        OfferLetterPdfService offerLetterPdfService,
        RecruitmentMapper mapper,
        RecruitmentProperties properties,
        ApplicationEventPublisher eventPublisher,
        ObjectMapper objectMapper
    ) {
        this.offerRepository = offerRepository;
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.employeeService = employeeService;
        this.payrollServiceProvider = payrollServiceProvider;
        this.workflowService = workflowService;
        this.offerLetterPdfService = offerLetterPdfService;
        this.mapper = mapper;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<JobOfferResponse> listOffers(
        OfferStatus status,
        UUID applicationId,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        requireOfferAccess(principal);
        Specification<JobOffer> spec = (root, q, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (applicationId != null) {
                predicates.add(cb.equal(root.get("jobApplication").get("id"), applicationId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<JobOffer> result = offerRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(mapper::toOfferResponse));
    }

    @Transactional(readOnly = true)
    public JobOfferResponse getOffer(UUID id, AuthUserPrincipal principal) {
        requireOfferAccess(principal);
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        return mapper.toOfferResponse(offer);
    }

    @Transactional
    public JobOfferResponse createDraftOffer(JobOfferRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobApplication app = applicationRepository.findWithDetailsById(req.applicationId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job application not found."));
        if (!OFFER_ELIGIBLE_STAGES.contains(app.getCurrentStage())) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot create an offer for application in stage " + app.getCurrentStage() + "."
            );
        }
        if (offerRepository.existsByJobApplication_IdAndStatusIn(app.getId(), ACTIVE_CONFLICTING_OFFERS)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "An active offer already exists for this application. Withdraw or wait for resolution before creating a new revision."
            );
        }
        validateOfferDates(req);
        Department dept = departmentRepository.findById(req.departmentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Department not found."));

        List<JobOffer> history = offerRepository.findByJobApplication_IdOrderByRevisionNumberDesc(app.getId());
        int nextRev = history.isEmpty() ? 1 : (history.get(0).getRevisionNumber() + 1);

        JobOffer offer = new JobOffer();
        offer.setJobApplication(app);
        offer.setOfferNumber(generateOfferNumber());
        offer.setRevisionNumber(nextRev);
        applyOfferFields(offer, req, dept);
        offer.setStatus(OfferStatus.DRAFT);
        offer.setCreatedBy(resolveUser(principal));

        JobOffer saved = offerRepository.save(offer);
        return mapper.toOfferResponse(offerRepository.findWithDetailsById(saved.getId()).orElse(saved));
    }

    @Transactional
    public JobOfferResponse updateDraftOffer(UUID id, JobOfferRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (offer.getStatus() != OfferStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "Only DRAFT offers can be edited.");
        }
        validateOfferDates(req);
        Department dept = departmentRepository.findById(req.departmentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Department not found."));
        applyOfferFields(offer, req, dept);
        return mapper.toOfferResponse(offerRepository.save(offer));
    }

    @Transactional
    public JobOfferResponse submitForApproval(UUID id, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (offer.getStatus() != OfferStatus.DRAFT) {
            throw new ApiException(HttpStatus.CONFLICT, "Only DRAFT offers can be submitted for approval.");
        }
        if (offer.getOfferExpiryDate().isBefore(businessToday())) {
            throw new ApiException(HttpStatus.CONFLICT, "Offer expiry date has already passed.");
        }
        User actor = resolveUser(principal);
        offer.setStatus(OfferStatus.PENDING_APPROVAL);
        offer.setSubmittedBy(actor);
        JobOffer saved = offerRepository.save(offer);

        eventPublisher.publishEvent(new RecruitmentLifecycleEvent(
            RecruitmentLifecycleEvent.Kind.OFFER_APPROVAL_REQUESTED,
            saved.getId(),
            "JOB_OFFER",
            saved.getOfferNumber() + " (" + saved.getJobApplication().getJobOpening().getJobTitle() + ")",
            actor.getId(),
            actor.getEmail(),
            findActiveUsers(Role.SUPER_ADMIN)
        ));
        return mapper.toOfferResponse(saved);
    }

    @Transactional
    public JobOfferResponse approveOffer(UUID id, OfferActionRequest req, AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        boolean canApprove = role == Role.SUPER_ADMIN || (role == Role.HR_ADMIN && properties.isAllowHrOfferApproval());
        if (!canApprove) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Only SUPER_ADMIN may approve job offers unless HR offer approval is explicitly enabled."
            );
        }
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (offer.getStatus() != OfferStatus.PENDING_APPROVAL) {
            throw new ApiException(HttpStatus.CONFLICT, "Only PENDING_APPROVAL offers can be approved.");
        }
        if (offer.getOfferExpiryDate().isBefore(businessToday())) {
            offer.setStatus(OfferStatus.EXPIRED);
            offerRepository.save(offer);
            throw new ApiException(HttpStatus.CONFLICT, "Offer has expired and cannot be approved.");
        }

        User approver = resolveUser(principal);
        offer.setStatus(OfferStatus.APPROVED);
        offer.setApprovedBy(approver);
        offer.setApprovedAt(OffsetDateTime.now());
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            offer.setDecisionNotes(req.notes().trim());
        }
        offer.setApprovedSnapshotJson(serializeSnapshot(offer));

        JobOffer saved = offerRepository.save(offer);
        List<UUID> recipients = new ArrayList<>(findActiveUsers(Role.HR_ADMIN));
        eventPublisher.publishEvent(new RecruitmentLifecycleEvent(
            RecruitmentLifecycleEvent.Kind.OFFER_APPROVED,
            saved.getId(),
            "JOB_OFFER",
            saved.getOfferNumber() + " (" + saved.getJobApplication().getJobOpening().getJobTitle() + ")",
            approver.getId(),
            approver.getEmail(),
            recipients
        ));
        return mapper.toOfferResponse(saved);
    }

    @Transactional
    public JobOfferResponse releaseOffer(UUID id, OfferActionRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (offer.getStatus() != OfferStatus.APPROVED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only APPROVED offers can be released to candidates.");
        }
        if (offer.getOfferExpiryDate().isBefore(businessToday())) {
            offer.setStatus(OfferStatus.EXPIRED);
            offerRepository.save(offer);
            throw new ApiException(HttpStatus.CONFLICT, "Offer has expired before release.");
        }
        offer.setStatus(OfferStatus.RELEASED);
        offer.setReleasedAt(OffsetDateTime.now());
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            offer.setDecisionNotes(req.notes().trim());
        }
        JobOffer saved = offerRepository.save(offer);

        JobApplication app = saved.getJobApplication();
        RecruitmentStage prev = app.getCurrentStage();
        app.setCurrentStage(RecruitmentStage.OFFER_RELEASED);
        applicationRepository.save(app);
        workflowService.recordStageHistory(
            app,
            prev,
            RecruitmentStage.OFFER_RELEASED,
            resolveUser(principal),
            "Offer " + saved.getOfferNumber() + " released"
        );
        return mapper.toOfferResponse(saved);
    }

    @Transactional
    public JobOfferResponse acceptOffer(UUID id, OfferActionRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (offer.getStatus() != OfferStatus.RELEASED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only RELEASED offers can be marked accepted.");
        }
        if (offer.getOfferExpiryDate().isBefore(businessToday())) {
            offer.setStatus(OfferStatus.EXPIRED);
            offerRepository.save(offer);
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Offer expired on " + offer.getOfferExpiryDate() + " and cannot be accepted without renewal."
            );
        }

        User actor = resolveUser(principal);
        offer.setStatus(OfferStatus.ACCEPTED);
        offer.setAcceptedAt(OffsetDateTime.now());
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            offer.setDecisionNotes(req.notes().trim());
        }
        JobOffer saved = offerRepository.save(offer);

        JobApplication app = saved.getJobApplication();
        RecruitmentStage prev = app.getCurrentStage();
        app.setCurrentStage(RecruitmentStage.OFFER_ACCEPTED);
        applicationRepository.save(app);
        workflowService.recordStageHistory(
            app,
            prev,
            RecruitmentStage.OFFER_ACCEPTED,
            actor,
            "Offer acceptance recorded manually by HR"
        );

        List<UUID> notifyTargets = new ArrayList<>(findActiveUsers(Role.SUPER_ADMIN));
        if (app.getJobOpening().getHiringManager() != null && app.getJobOpening().getHiringManager().getUser() != null) {
            notifyTargets.add(app.getJobOpening().getHiringManager().getUser().getId());
        }
        eventPublisher.publishEvent(new RecruitmentLifecycleEvent(
            RecruitmentLifecycleEvent.Kind.OFFER_ACCEPTED,
            saved.getId(),
            "JOB_OFFER",
            saved.getOfferNumber() + " (" + app.getJobOpening().getJobTitle() + ")",
            actor.getId(),
            actor.getEmail(),
            notifyTargets
        ));
        return mapper.toOfferResponse(saved);
    }

    @Transactional
    public JobOfferResponse declineOffer(UUID id, OfferActionRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (offer.getStatus() != OfferStatus.RELEASED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only RELEASED offers can be marked declined.");
        }
        offer.setStatus(OfferStatus.DECLINED);
        offer.setDeclinedAt(OffsetDateTime.now());
        if (req != null && req.notes() != null && !req.notes().isBlank()) {
            offer.setDecisionNotes(req.notes().trim());
        }
        JobOffer saved = offerRepository.save(offer);

        JobApplication app = saved.getJobApplication();
        RecruitmentStage prev = app.getCurrentStage();
        app.setCurrentStage(RecruitmentStage.OFFER_DECLINED);
        applicationRepository.save(app);
        workflowService.recordStageHistory(
            app,
            prev,
            RecruitmentStage.OFFER_DECLINED,
            resolveUser(principal),
            req != null && req.notes() != null ? req.notes().trim() : "Offer declined"
        );
        return mapper.toOfferResponse(saved);
    }

    @Transactional
    public JobOfferResponse withdrawOffer(UUID id, OfferActionRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        if (req == null || req.notes() == null || req.notes().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Withdrawal reason is required.");
        }
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (offer.getStatus() == OfferStatus.ACCEPTED
            || offer.getStatus() == OfferStatus.WITHDRAWN
            || offer.getStatus() == OfferStatus.DECLINED) {
            throw new ApiException(HttpStatus.CONFLICT, "Offer in status " + offer.getStatus() + " cannot be withdrawn.");
        }
        OfferStatus prevOfferStatus = offer.getStatus();
        offer.setStatus(OfferStatus.WITHDRAWN);
        offer.setWithdrawnAt(OffsetDateTime.now());
        offer.setWithdrawalReason(req.notes().trim());
        JobOffer saved = offerRepository.save(offer);

        JobApplication app = saved.getJobApplication();
        if (prevOfferStatus == OfferStatus.RELEASED && app.getCurrentStage() == RecruitmentStage.OFFER_RELEASED) {
            app.setCurrentStage(RecruitmentStage.SELECTED);
            applicationRepository.save(app);
            workflowService.recordStageHistory(
                app,
                RecruitmentStage.OFFER_RELEASED,
                RecruitmentStage.SELECTED,
                resolveUser(principal),
                "Offer withdrawn: " + req.notes().trim()
            );
        }
        return mapper.toOfferResponse(saved);
    }

    @Transactional(readOnly = true)
    public OfferPdfDownload downloadOfferPdf(UUID id, AuthUserPrincipal principal) {
        requireOfferAccess(principal);
        JobOffer offer = offerRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job offer not found."));
        if (!DOWNLOADABLE_OFFER_STATUSES.contains(offer.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Offer letter PDF is available only after offer approval.");
        }
        return new OfferPdfDownload(offer.getOfferNumber() + ".pdf", offerLetterPdfService.generateOfferPdf(offer));
    }

    @Transactional
    public HireCandidateResponse convertCandidateToEmployee(
        UUID applicationId,
        HireCandidateRequest req,
        AuthUserPrincipal principal
    ) {
        requireHrOrSuperAdmin(principal);

        JobApplication lockedApp = applicationRepository.findLockedById(applicationId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job application not found."));
        JobApplication app = applicationRepository.findWithDetailsById(lockedApp.getId()).orElse(lockedApp);

        if (app.getHiredEmployee() != null || app.getCurrentStage() == RecruitmentStage.HIRED) {
            throw new ApiException(HttpStatus.CONFLICT, "Candidate application has already been converted to an employee.");
        }
        if (app.getCurrentStage() != RecruitmentStage.OFFER_ACCEPTED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Candidate can be converted only after offer acceptance (current stage: " + app.getCurrentStage() + ")."
            );
        }

        JobOffer acceptedOffer = offerRepository.findTopByJobApplication_IdAndStatusOrderByRevisionNumberDesc(
            app.getId(),
            OfferStatus.ACCEPTED
        ).orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "No accepted job offer found for this application."));

        JobOpening lockedJob = jobRepository.findLockedById(app.getJobOpening().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job opening not found."));

        boolean overrideVacancy = req != null
            && req.overrideVacancyLimitReason() != null
            && !req.overrideVacancyLimitReason().isBlank();
        if (lockedJob.getFilledVacancies() >= lockedJob.getNumberOfVacancies()) {
            if (!overrideVacancy || principal.getUser().getRole() != Role.SUPER_ADMIN) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Vacancy limit reached (" + lockedJob.getFilledVacancies() + "/" + lockedJob.getNumberOfVacancies()
                        + "). Authorized SUPER_ADMIN override reason is required."
                );
            }
        }

        Candidate candidate = app.getCandidate();
        String email = candidate.getEmail().trim().toLowerCase(Locale.ROOT);
        if (employeeRepository.existsByEmailIgnoreCase(email) || userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An active employee or user account already exists with email '" + email + "'.");
        }

        String empCode = (req != null && req.employeeCode() != null && !req.employeeCode().isBlank())
            ? req.employeeCode().trim().toUpperCase(Locale.ROOT)
            : generateNextEmployeeCode();

        LocalDate doj = (req != null && req.dateOfJoining() != null)
            ? req.dateOfJoining()
            : acceptedOffer.getProposedJoiningDate();
        LocalDate today = businessToday();
        // Employee model uses INACTIVE for future joiners until effective start date.
        EmploymentStatus status = doj.isAfter(today) ? EmploymentStatus.INACTIVE : EmploymentStatus.ACTIVE;

        UUID managerId = (req != null && req.reportingManagerId() != null)
            ? req.reportingManagerId()
            : (lockedJob.getHiringManager() != null ? lockedJob.getHiringManager().getId() : null);
        String workLocation = (req != null && req.workLocation() != null && !req.workLocation().isBlank())
            ? req.workLocation().trim()
            : lockedJob.getWorkLocation();

        List<String> skills = Arrays.stream(candidate.getSkills().split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .limit(20)
            .toList();

        CreateEmployeeRequest empReq = new CreateEmployeeRequest(
            empCode,
            candidate.getFirstName(),
            candidate.getLastName(),
            null,
            null,
            email,
            candidate.getPhone(),
            null,
            candidate.getCurrentLocation(),
            null,
            acceptedOffer.getDepartment().getId(),
            acceptedOffer.getDesignation(),
            acceptedOffer.getEmploymentType(),
            doj,
            managerId,
            workLocation,
            status,
            null,
            null,
            skills
        );

        EmployeeResponse createdEmp = employeeService.createEmployee(empReq);
        Employee hiredEntity = employeeRepository.findWithDetailsById(createdEmp.id())
            .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Created employee record missing."));

        app.setHiredEmployee(hiredEntity);
        app.setHiredAt(OffsetDateTime.now());
        RecruitmentStage prevStage = app.getCurrentStage();
        app.setCurrentStage(RecruitmentStage.HIRED);
        applicationRepository.save(app);

        String auditNote = overrideVacancy
            ? "Converted to employee " + createdEmp.employeeCode() + " (Vacancy override: " + req.overrideVacancyLimitReason().trim() + ")"
            : "Converted to employee " + createdEmp.employeeCode();
        workflowService.recordStageHistory(app, prevStage, RecruitmentStage.HIRED, resolveUser(principal), auditNote);

        lockedJob.setFilledVacancies(lockedJob.getFilledVacancies() + 1);
        if (lockedJob.getFilledVacancies() >= lockedJob.getNumberOfVacancies() && lockedJob.getStatus() == JobStatus.OPEN) {
            lockedJob.setStatus(JobStatus.CLOSED);
            lockedJob.setClosedAt(OffsetDateTime.now());
            lockedJob.setStatusReason("All approved vacancies filled.");
        }
        jobRepository.save(lockedJob);

        boolean salaryAssigned = false;
        UUID salaryAssignmentId = null;
        if (req != null && req.createSalaryAssignment()) {
            if (req.salaryStructureId() == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "salaryStructureId is required when assigning salary on conversion.");
            }
            PayrollService payrollService = payrollServiceProvider.getIfAvailable();
            if (payrollService != null) {
                EmployeeSalaryResponse sal = payrollService.assignEmployeeSalary(
                    createdEmp.id(),
                    new AssignEmployeeSalaryRequest(
                        req.salaryStructureId(),
                        acceptedOffer.getOfferedMonthlyGross(),
                        doj,
                        null,
                        acceptedOffer.getCurrency(),
                        "New hire compensation from offer " + acceptedOffer.getOfferNumber()
                    ),
                    principal
                );
                salaryAssigned = true;
                salaryAssignmentId = sal.id();
            }
        }

        List<UUID> hireNotifyUsers = new ArrayList<>(findActiveUsers(Role.SUPER_ADMIN));
        hireNotifyUsers.addAll(findActiveUsers(Role.HR_ADMIN));
        if (lockedJob.getHiringManager() != null && lockedJob.getHiringManager().getUser() != null) {
            hireNotifyUsers.add(lockedJob.getHiringManager().getUser().getId());
        }
        User actor = resolveUser(principal);
        eventPublisher.publishEvent(new RecruitmentLifecycleEvent(
            RecruitmentLifecycleEvent.Kind.CANDIDATE_HIRED,
            app.getId(),
            "JOB_APPLICATION",
            createdEmp.employeeCode() + " onboarded for " + lockedJob.getJobCode() + " (" + lockedJob.getJobTitle() + ")",
            actor.getId(),
            actor.getEmail(),
            hireNotifyUsers
        ));

        return new HireCandidateResponse(
            app.getId(),
            createdEmp.id(),
            createdEmp.employeeCode(),
            (createdEmp.firstName() + " " + createdEmp.lastName()).trim(),
            createdEmp.email(),
            createdEmp.department() != null ? createdEmp.department().departmentName() : acceptedOffer.getDepartment().getDepartmentName(),
            createdEmp.designation(),
            createdEmp.dateOfJoining(),
            createdEmp.employmentStatus(),
            salaryAssigned,
            salaryAssignmentId
        );
    }

    private void validateOfferDates(JobOfferRequest req) {
        if (req.offerExpiryDate().isBefore(businessToday())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Offer expiry date cannot be in the past.");
        }
        if (req.offeredMonthlyGross().compareTo(req.offeredAnnualCtc()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Offered monthly gross cannot exceed annual CTC.");
        }
    }

    private void applyOfferFields(JobOffer offer, JobOfferRequest req, Department dept) {
        offer.setDesignation(req.designation().trim());
        offer.setDepartment(dept);
        offer.setEmploymentType(req.employmentType());
        offer.setOfferedAnnualCtc(req.offeredAnnualCtc().setScale(2, RoundingMode.HALF_UP));
        offer.setOfferedMonthlyGross(req.offeredMonthlyGross().setScale(2, RoundingMode.HALF_UP));
        offer.setCurrency(
            req.currency() != null && !req.currency().isBlank()
                ? req.currency().trim().toUpperCase(Locale.ROOT)
                : properties.getDefaultCurrency()
        );
        offer.setProposedJoiningDate(req.proposedJoiningDate());
        offer.setOfferExpiryDate(req.offerExpiryDate());
        offer.setTerms(req.terms() != null ? req.terms().trim() : null);
    }

    private String generateOfferNumber() {
        int year = businessToday().getYear();
        long seq = offerRepository.count() + 1;
        String candidate = "OFR-" + year + "-" + String.format("%04d", seq);
        while (offerRepository.existsByOfferNumberIgnoreCase(candidate)) {
            seq++;
            candidate = "OFR-" + year + "-" + String.format("%04d", seq);
        }
        return candidate;
    }

    private String generateNextEmployeeCode() {
        long next = employeeRepository.count() + 1;
        String code = "EMP-" + String.format("%04d", next);
        while (employeeRepository.existsByEmployeeCodeIgnoreCase(code)) {
            next++;
            code = "EMP-" + String.format("%04d", next);
        }
        return code;
    }

    private String serializeSnapshot(JobOffer offer) {
        try {
            return objectMapper.writeValueAsString(mapper.toOfferResponse(offer));
        } catch (JsonProcessingException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to snapshot approved offer.");
        }
    }

    private void requireOfferAccess(AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        boolean allowed = role == Role.SUPER_ADMIN
            || role == Role.HR_ADMIN
            || (role == Role.SENIOR_MANAGER && properties.isAllowManagerCompensationView());
        if (!allowed) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to access confidential compensation and offer records.");
        }
    }

    private void requireHrOrSuperAdmin(AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        if (role != Role.SUPER_ADMIN && role != Role.HR_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only HR_ADMIN or SUPER_ADMIN may manage offers and candidate conversions.");
        }
    }

    private User resolveUser(AuthUserPrincipal principal) {
        return userRepository.findById(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user not found."));
    }

    private List<UUID> findActiveUsers(Role role) {
        return userRepository.findByRoleInAndStatus(List.of(role), AccountStatus.ACTIVE).stream()
            .map(User::getId)
            .toList();
    }

    private LocalDate businessToday() {
        return LocalDate.now(ZoneId.of(properties.getTimezone()));
    }

    public record OfferPdfDownload(String filename, byte[] bytes) {
    }
}
