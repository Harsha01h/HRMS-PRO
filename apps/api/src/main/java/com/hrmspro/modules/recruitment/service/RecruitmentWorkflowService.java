package com.hrmspro.modules.recruitment.service;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.Interview;
import com.hrmspro.modules.recruitment.domain.InterviewFeedback;
import com.hrmspro.modules.recruitment.domain.InterviewStatus;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.domain.RecruitmentStageHistory;
import com.hrmspro.modules.recruitment.dto.CancelInterviewRequest;
import com.hrmspro.modules.recruitment.dto.ChangeStageRequest;
import com.hrmspro.modules.recruitment.dto.CreateApplicationRequest;
import com.hrmspro.modules.recruitment.dto.InterviewFeedbackResponse;
import com.hrmspro.modules.recruitment.dto.InterviewResponse;
import com.hrmspro.modules.recruitment.dto.JobApplicationResponse;
import com.hrmspro.modules.recruitment.dto.RecruitmentStageHistoryResponse;
import com.hrmspro.modules.recruitment.dto.ScheduleInterviewRequest;
import com.hrmspro.modules.recruitment.dto.SubmitFeedbackRequest;
import com.hrmspro.modules.recruitment.dto.UpdateInterviewRequest;
import com.hrmspro.modules.recruitment.repository.CandidateRepository;
import com.hrmspro.modules.recruitment.repository.InterviewFeedbackRepository;
import com.hrmspro.modules.recruitment.repository.InterviewRepository;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.recruitment.repository.RecruitmentStageHistoryRepository;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.RecruitmentLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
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
public class RecruitmentWorkflowService {

    private static final EnumSet<RecruitmentStage> INACTIVE_APPLICATION_STAGES =
        EnumSet.of(RecruitmentStage.REJECTED, RecruitmentStage.WITHDRAWN);

    private static final EnumSet<InterviewStatus> ACTIVE_INTERVIEW_STATUSES =
        EnumSet.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED);

    private static final EnumSet<RecruitmentStage> INTERVIEW_BLOCKED_STAGES =
        EnumSet.of(RecruitmentStage.HIRED, RecruitmentStage.REJECTED, RecruitmentStage.WITHDRAWN);

    private final JobOpeningRepository jobRepository;
    private final CandidateRepository candidateRepository;
    private final JobApplicationRepository applicationRepository;
    private final RecruitmentStageHistoryRepository stageHistoryRepository;
    private final InterviewRepository interviewRepository;
    private final InterviewFeedbackRepository feedbackRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final RecruitmentPipelineValidator pipelineValidator;
    private final RecruitmentMapper mapper;
    private final RecruitmentProperties properties;
    private final ApplicationEventPublisher eventPublisher;

    public RecruitmentWorkflowService(
        JobOpeningRepository jobRepository,
        CandidateRepository candidateRepository,
        JobApplicationRepository applicationRepository,
        RecruitmentStageHistoryRepository stageHistoryRepository,
        InterviewRepository interviewRepository,
        InterviewFeedbackRepository feedbackRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        RecruitmentPipelineValidator pipelineValidator,
        RecruitmentMapper mapper,
        RecruitmentProperties properties,
        ApplicationEventPublisher eventPublisher
    ) {
        this.jobRepository = jobRepository;
        this.candidateRepository = candidateRepository;
        this.applicationRepository = applicationRepository;
        this.stageHistoryRepository = stageHistoryRepository;
        this.interviewRepository = interviewRepository;
        this.feedbackRepository = feedbackRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.pipelineValidator = pipelineValidator;
        this.mapper = mapper;
        this.properties = properties;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public JobApplicationResponse createApplication(CreateApplicationRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOpening job = jobRepository.findWithDetailsById(req.jobOpeningId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job opening not found."));
        if (job.getStatus() != JobStatus.OPEN) {
            throw new ApiException(HttpStatus.CONFLICT, "Applications are accepted only for OPEN job openings.");
        }
        if (job.getApplicationDeadline() != null
            && job.getApplicationDeadline().isBefore(LocalDate.now(ZoneId.of(properties.getTimezone())))) {
            throw new ApiException(HttpStatus.CONFLICT, "The application deadline for this job opening has passed.");
        }

        Candidate candidate = candidateRepository.findById(req.candidateId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found."));
        if (candidate.isArchived()) {
            throw new ApiException(HttpStatus.CONFLICT, "Archived candidate profiles cannot apply to openings.");
        }
        if (applicationRepository.existsByCandidate_IdAndJobOpening_IdAndCurrentStageNotIn(
            candidate.getId(),
            job.getId(),
            INACTIVE_APPLICATION_STAGES
        )) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Candidate already has an active application for this job opening."
            );
        }

        Employee recruiter = req.assignedRecruiterId() != null
            ? employeeRepository.findWithDetailsById(req.assignedRecruiterId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Assigned recruiter not found."))
            : job.getRecruiter();

        JobApplication app = new JobApplication();
        app.setCandidate(candidate);
        app.setJobOpening(job);
        app.setApplicationDate(LocalDate.now(ZoneId.of(properties.getTimezone())));
        app.setCurrentStage(RecruitmentStage.APPLIED);
        app.setAssignedRecruiter(recruiter);
        app.setScreeningNotes(req.screeningNotes() != null ? req.screeningNotes().trim() : null);

        JobApplication saved = applicationRepository.save(app);
        recordStageHistory(saved, null, RecruitmentStage.APPLIED, resolveUser(principal), "Application registered");

        return mapper.toApplicationResponse(applicationRepository.findWithDetailsById(saved.getId()).orElse(saved), true);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobApplicationResponse> listApplications(
        UUID jobOpeningId,
        RecruitmentStage stage,
        String search,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        Role role = principal.getUser().getRole();
        if (role == Role.EMPLOYEE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Employees do not have access to recruitment applications.");
        }
        UUID uid = principal.getUser().getId();
        boolean includeSensitive = isHrOrSuperAdmin(role);

        Specification<JobApplication> spec = (root, q, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role == Role.SENIOR_MANAGER) {
                predicates.add(cb.or(
                    cb.equal(root.get("jobOpening").get("hiringManager").get("user").get("id"), uid),
                    cb.equal(root.get("jobOpening").get("department").get("departmentHead").get("id"), uid)
                ));
            }
            if (jobOpeningId != null) {
                predicates.add(cb.equal(root.get("jobOpening").get("id"), jobOpeningId));
            }
            if (stage != null) {
                predicates.add(cb.equal(root.get("currentStage"), stage));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("candidate").get("firstName")), pattern),
                    cb.like(cb.lower(root.get("candidate").get("lastName")), pattern),
                    cb.like(cb.lower(root.get("candidate").get("candidateCode")), pattern),
                    cb.like(cb.lower(root.get("jobOpening").get("jobTitle")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Direction.DESC, "updatedAt")
        );
        Page<JobApplication> result = applicationRepository.findAll(spec, pageable);
        return PageResponse.from(result.map(a -> mapper.toApplicationResponse(a, includeSensitive)));
    }

    @Transactional(readOnly = true)
    public JobApplicationResponse getApplication(UUID id, AuthUserPrincipal principal) {
        JobApplication app = applicationRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found."));
        enforceApplicationAccess(app, principal);
        return mapper.toApplicationResponse(app, isHrOrSuperAdmin(principal.getUser().getRole()));
    }

    @Transactional
    public JobApplicationResponse changeStage(UUID id, ChangeStageRequest req, AuthUserPrincipal principal) {
        JobApplication locked = applicationRepository.findLockedById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found."));
        JobApplication app = applicationRepository.findWithDetailsById(locked.getId()).orElse(locked);
        enforceApplicationAccess(app, principal);

        Role role = principal.getUser().getRole();
        pipelineValidator.validateManualTransition(app.getCurrentStage(), req.targetStage(), req.reason(), role);

        RecruitmentStage prev = app.getCurrentStage();
        app.setCurrentStage(req.targetStage());
        if (req.targetStage() == RecruitmentStage.REJECTED) {
            app.setRejectionReason(req.reason().trim());
        } else if (prev == RecruitmentStage.REJECTED) {
            app.setRejectionReason(null);
        }
        if (req.screeningNotes() != null) {
            app.setScreeningNotes(req.screeningNotes().trim());
        }

        JobApplication saved = applicationRepository.save(app);
        recordStageHistory(
            saved,
            prev,
            req.targetStage(),
            resolveUser(principal),
            req.reason() != null ? req.reason().trim() : null
        );
        return mapper.toApplicationResponse(saved, isHrOrSuperAdmin(role));
    }

    @Transactional(readOnly = true)
    public List<RecruitmentStageHistoryResponse> getApplicationHistory(UUID applicationId, AuthUserPrincipal principal) {
        JobApplication app = applicationRepository.findWithDetailsById(applicationId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found."));
        enforceApplicationAccess(app, principal);
        return stageHistoryRepository.findByJobApplication_IdOrderByChangedAtAsc(applicationId)
            .stream()
            .map(mapper::toStageHistoryResponse)
            .toList();
    }

    @Transactional
    public InterviewResponse scheduleInterview(ScheduleInterviewRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        if (!req.scheduledEnd().isAfter(req.scheduledStart())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Interview end time must be after start time.");
        }

        JobApplication app = applicationRepository.findWithDetailsById(req.applicationId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job application not found."));
        if (INTERVIEW_BLOCKED_STAGES.contains(app.getCurrentStage())) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot schedule interviews for application in stage " + app.getCurrentStage() + ".");
        }

        Set<Employee> interviewers = resolveActiveInterviewers(req.interviewerIds());
        List<UUID> interviewerIds = interviewers.stream().map(Employee::getId).toList();

        if (interviewRepository.existsInterviewerScheduleConflict(
            interviewerIds,
            ACTIVE_INTERVIEW_STATUSES,
            req.scheduledStart(),
            req.scheduledEnd()
        )) {
            throw new ApiException(HttpStatus.CONFLICT, "One or more selected interviewers have an overlapping interview schedule.");
        }

        if (interviewRepository.existsCandidateScheduleConflict(
            app.getCandidate().getId(),
            ACTIVE_INTERVIEW_STATUSES,
            req.scheduledStart(),
            req.scheduledEnd()
        )) {
            throw new ApiException(HttpStatus.CONFLICT, "The candidate already has an overlapping interview during this time slot.");
        }

        User actor = resolveUser(principal);
        Interview interview = new Interview();
        interview.setJobApplication(app);
        interview.setInterviewRound(req.interviewRound());
        interview.setInterviewType(req.interviewType());
        interview.setScheduledStart(req.scheduledStart());
        interview.setScheduledEnd(req.scheduledEnd());
        interview.setInterviewers(interviewers);
        interview.setMeetingLink(req.meetingLink() != null ? req.meetingLink().trim() : null);
        interview.setLocation(req.location() != null ? req.location().trim() : null);
        interview.setInstructions(req.instructions() != null ? req.instructions().trim() : null);
        interview.setStatus(InterviewStatus.SCHEDULED);
        interview.setCreatedBy(actor);

        Interview saved = interviewRepository.save(interview);

        if (app.getCurrentStage() == RecruitmentStage.APPLIED
            || app.getCurrentStage() == RecruitmentStage.SCREENING
            || app.getCurrentStage() == RecruitmentStage.SHORTLISTED) {
            RecruitmentStage prev = app.getCurrentStage();
            app.setCurrentStage(RecruitmentStage.INTERVIEW_SCHEDULED);
            applicationRepository.save(app);
            recordStageHistory(app, prev, RecruitmentStage.INTERVIEW_SCHEDULED, actor, "Interview Round " + req.interviewRound() + " scheduled");
        }

        publishInterviewEvent(
            RecruitmentLifecycleEvent.Kind.INTERVIEW_SCHEDULED,
            saved,
            actor,
            extractInterviewerUserIds(interviewers)
        );
        return mapper.toInterviewResponse(interviewRepository.findWithDetailsById(saved.getId()).orElse(saved), 0);
    }

    @Transactional
    public InterviewResponse updateOrRescheduleInterview(
        UUID id,
        UpdateInterviewRequest req,
        AuthUserPrincipal principal
    ) {
        requireHrOrSuperAdmin(principal);
        Interview interview = interviewRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Interview not found."));
        if (!req.scheduledEnd().isAfter(req.scheduledStart())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Interview end time must be after start time.");
        }
        if (interview.getStatus() == InterviewStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Cancelled interviews cannot be updated.");
        }

        boolean timeChanged = !req.scheduledStart().equals(interview.getScheduledStart())
            || !req.scheduledEnd().equals(interview.getScheduledEnd());

        Set<Employee> interviewers = resolveActiveInterviewers(req.interviewerIds());
        List<UUID> interviewerIds = interviewers.stream().map(Employee::getId).toList();

        if (req.status() == null || ACTIVE_INTERVIEW_STATUSES.contains(req.status())) {
            if (interviewRepository.existsInterviewerScheduleConflictExcludingId(
                interviewerIds,
                ACTIVE_INTERVIEW_STATUSES,
                req.scheduledStart(),
                req.scheduledEnd(),
                id
            )) {
                throw new ApiException(HttpStatus.CONFLICT, "Interviewer schedule overlaps with another active interview.");
            }
            if (interviewRepository.existsCandidateScheduleConflictExcludingId(
                interview.getJobApplication().getCandidate().getId(),
                ACTIVE_INTERVIEW_STATUSES,
                req.scheduledStart(),
                req.scheduledEnd(),
                id
            )) {
                throw new ApiException(HttpStatus.CONFLICT, "Candidate schedule overlaps with another active interview.");
            }
        }

        User actor = resolveUser(principal);
        InterviewStatus nextStatus = req.status() != null
            ? req.status()
            : (timeChanged ? InterviewStatus.RESCHEDULED : interview.getStatus());

        interview.setInterviewRound(req.interviewRound());
        interview.setInterviewType(req.interviewType());
        interview.setScheduledStart(req.scheduledStart());
        interview.setScheduledEnd(req.scheduledEnd());
        interview.setInterviewers(interviewers);
        interview.setMeetingLink(req.meetingLink() != null ? req.meetingLink().trim() : null);
        interview.setLocation(req.location() != null ? req.location().trim() : null);
        interview.setInstructions(req.instructions() != null ? req.instructions().trim() : null);
        interview.setStatus(nextStatus);
        if (req.rescheduleReason() != null && !req.rescheduleReason().isBlank()) {
            interview.setRescheduleReason(req.rescheduleReason().trim());
        }

        Interview saved = interviewRepository.save(interview);

        JobApplication app = saved.getJobApplication();
        if (nextStatus == InterviewStatus.COMPLETED && app.getCurrentStage() == RecruitmentStage.INTERVIEW_SCHEDULED) {
            app.setCurrentStage(RecruitmentStage.INTERVIEW_IN_PROGRESS);
            applicationRepository.save(app);
            recordStageHistory(app, RecruitmentStage.INTERVIEW_SCHEDULED, RecruitmentStage.INTERVIEW_IN_PROGRESS, actor, "Interview completed; awaiting feedback review");
            publishInterviewEvent(
                RecruitmentLifecycleEvent.Kind.INTERVIEW_FEEDBACK_PENDING,
                saved,
                actor,
                extractInterviewerUserIds(interviewers)
            );
        } else if (nextStatus == InterviewStatus.RESCHEDULED) {
            publishInterviewEvent(
                RecruitmentLifecycleEvent.Kind.INTERVIEW_RESCHEDULED,
                saved,
                actor,
                extractInterviewerUserIds(interviewers)
            );
        }

        int fbCount = feedbackRepository.findByInterview_IdOrderBySubmittedAtDesc(id).size();
        return mapper.toInterviewResponse(saved, fbCount);
    }

    @Transactional
    public InterviewResponse cancelInterview(UUID id, CancelInterviewRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        Interview interview = interviewRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Interview not found."));
        if (interview.getStatus() == InterviewStatus.COMPLETED || interview.getStatus() == InterviewStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Interview in status " + interview.getStatus() + " cannot be cancelled.");
        }
        interview.setStatus(InterviewStatus.CANCELLED);
        interview.setCancellationReason(req.reason().trim());
        Interview saved = interviewRepository.save(interview);

        publishInterviewEvent(
            RecruitmentLifecycleEvent.Kind.INTERVIEW_CANCELLED,
            saved,
            resolveUser(principal),
            extractInterviewerUserIds(saved.getInterviewers())
        );
        return mapper.toInterviewResponse(saved, feedbackRepository.findByInterview_IdOrderBySubmittedAtDesc(id).size());
    }

    @Transactional(readOnly = true)
    public PageResponse<InterviewResponse> listInterviews(
        UUID applicationId,
        InterviewStatus status,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        Role role = principal.getUser().getRole();
        if (role == Role.EMPLOYEE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Use /interviews/my to view your assigned interviews.");
        }
        UUID uid = principal.getUser().getId();

        Specification<Interview> spec = (root, q, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role == Role.SENIOR_MANAGER) {
                Join<Interview, Employee> ivJoin = root.join("interviewers", jakarta.persistence.criteria.JoinType.LEFT);
                q.distinct(true);
                predicates.add(cb.or(
                    cb.equal(root.get("jobApplication").get("jobOpening").get("hiringManager").get("user").get("id"), uid),
                    cb.equal(root.get("jobApplication").get("jobOpening").get("department").get("departmentHead").get("id"), uid),
                    cb.equal(ivJoin.get("user").get("id"), uid)
                ));
            }
            if (applicationId != null) {
                predicates.add(cb.equal(root.get("jobApplication").get("id"), applicationId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(Sort.Direction.ASC, "scheduledStart"));
        return PageResponse.from(interviewRepository.findAll(spec, pageable)
            .map(i -> mapper.toInterviewResponse(i, feedbackRepository.findByInterview_IdOrderBySubmittedAtDesc(i.getId()).size())));
    }

    @Transactional(readOnly = true)
    public PageResponse<InterviewResponse> listMyInterviews(int page, int size, AuthUserPrincipal principal) {
        Employee self = employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee profile not found."));

        Specification<Interview> spec = (root, q, cb) -> {
            Join<Interview, Employee> ivJoin = root.join("interviewers");
            q.distinct(true);
            return cb.equal(ivJoin.get("id"), self.getId());
        };
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 50), Sort.by(Sort.Direction.ASC, "scheduledStart"));
        return PageResponse.from(interviewRepository.findAll(spec, pageable)
            .map(i -> mapper.toInterviewResponse(i, feedbackRepository.findByInterview_IdOrderBySubmittedAtDesc(i.getId()).size())));
    }

    @Transactional(readOnly = true)
    public InterviewResponse getInterview(UUID id, AuthUserPrincipal principal) {
        Interview i = interviewRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Interview not found."));
        enforceInterviewReadAccess(i, principal);
        return mapper.toInterviewResponse(i, feedbackRepository.findByInterview_IdOrderBySubmittedAtDesc(id).size());
    }

    @Transactional
    public InterviewFeedbackResponse submitFeedback(UUID interviewId, SubmitFeedbackRequest req, AuthUserPrincipal principal) {
        Interview interview = interviewRepository.findWithDetailsById(interviewId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Interview not found."));
        if (interview.getStatus() == InterviewStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Feedback cannot be submitted for a cancelled interview.");
        }

        Employee interviewer = employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Only an assigned active employee interviewer can submit feedback."));

        boolean isAssigned = interview.getInterviewers().stream()
            .anyMatch(e -> e.getId().equals(interviewer.getId()));
        if (!isAssigned) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Only interviewers assigned to this interview may submit their own feedback."
            );
        }
        if (feedbackRepository.existsByInterview_IdAndInterviewer_Id(interviewId, interviewer.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "You have already submitted feedback for this interview.");
        }

        InterviewFeedback fb = new InterviewFeedback();
        fb.setInterview(interview);
        fb.setInterviewer(interviewer);
        fb.setTechnicalRating(req.technicalRating());
        fb.setCommunicationRating(req.communicationRating());
        fb.setRelevantExperienceRating(req.relevantExperienceRating());
        fb.setRoleSuitabilityRating(req.roleSuitabilityRating());
        fb.setOverallRating(req.overallRating());
        fb.setStrengths(req.strengths() != null ? req.strengths().trim() : null);
        fb.setImprovementAreas(req.improvementAreas() != null ? req.improvementAreas().trim() : null);
        fb.setComments(req.comments() != null ? req.comments().trim() : null);
        fb.setRecommendation(req.recommendation());

        InterviewFeedback saved = feedbackRepository.save(fb);

        if (interview.getStatus() == InterviewStatus.SCHEDULED || interview.getStatus() == InterviewStatus.RESCHEDULED) {
            interview.setStatus(InterviewStatus.COMPLETED);
            interviewRepository.save(interview);
        }
        JobApplication app = interview.getJobApplication();
        if (app.getCurrentStage() == RecruitmentStage.INTERVIEW_SCHEDULED) {
            app.setCurrentStage(RecruitmentStage.INTERVIEW_IN_PROGRESS);
            applicationRepository.save(app);
            recordStageHistory(
                app,
                RecruitmentStage.INTERVIEW_SCHEDULED,
                RecruitmentStage.INTERVIEW_IN_PROGRESS,
                resolveUser(principal),
                "Interview feedback submitted by " + interviewer.getFirstName() + " " + interviewer.getLastName()
            );
        }

        return mapper.toFeedbackResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InterviewFeedbackResponse> listFeedback(UUID interviewId, AuthUserPrincipal principal) {
        Interview interview = interviewRepository.findWithDetailsById(interviewId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Interview not found."));
        Role role = principal.getUser().getRole();
        UUID uid = principal.getUser().getId();

        List<InterviewFeedback> all = feedbackRepository.findByInterview_IdOrderBySubmittedAtDesc(interviewId);
        if (isHrOrSuperAdmin(role)) {
            return all.stream().map(mapper::toFeedbackResponse).toList();
        }
        if (role == Role.SENIOR_MANAGER) {
            JobOpening j = interview.getJobApplication().getJobOpening();
            boolean hmMatch = j.getHiringManager() != null
                && j.getHiringManager().getUser() != null
                && j.getHiringManager().getUser().getId().equals(uid);
            boolean deptMatch = j.getDepartment().getDepartmentHead() != null
                && j.getDepartment().getDepartmentHead().getId().equals(uid);
            if (hmMatch || deptMatch) {
                return all.stream().map(mapper::toFeedbackResponse).toList();
            }
        }
        boolean isAssignedInterviewer = interview.getInterviewers().stream()
            .anyMatch(e -> e.getUser() != null && e.getUser().getId().equals(uid));
        if (isAssignedInterviewer) {
            // Non-manager assigned interviewers see ONLY their own submitted feedback, never peer interviewer notes.
            return all.stream()
                .filter(f -> f.getInterviewer().getUser() != null && f.getInterviewer().getUser().getId().equals(uid))
                .map(mapper::toFeedbackResponse)
                .toList();
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to view interview feedback.");
    }

    public void recordStageHistory(
        JobApplication app,
        RecruitmentStage prev,
        RecruitmentStage next,
        User actor,
        String reason
    ) {
        RecruitmentStageHistory hist = new RecruitmentStageHistory();
        hist.setJobApplication(app);
        hist.setPreviousStage(prev);
        hist.setNewStage(next);
        hist.setChangedBy(actor);
        hist.setReason(reason);
        stageHistoryRepository.save(hist);
    }

    private Set<Employee> resolveActiveInterviewers(List<UUID> ids) {
        Set<Employee> result = new LinkedHashSet<>();
        for (UUID id : ids) {
            Employee e = employeeRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Interviewer employee not found: " + id));
            if (e.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Interviewer " + e.getEmployeeCode() + " is not an active employee."
                );
            }
            result.add(e);
        }
        return result;
    }

    private void enforceApplicationAccess(JobApplication app, AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        if (isHrOrSuperAdmin(role)) {
            return;
        }
        if (role == Role.SENIOR_MANAGER) {
            UUID uid = principal.getUser().getId();
            JobOpening j = app.getJobOpening();
            boolean hmMatch = j.getHiringManager() != null
                && j.getHiringManager().getUser() != null
                && j.getHiringManager().getUser().getId().equals(uid);
            boolean deptMatch = j.getDepartment().getDepartmentHead() != null
                && j.getDepartment().getDepartmentHead().getId().equals(uid);
            if (hmMatch || deptMatch) {
                return;
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to access this recruitment application.");
    }

    private void enforceInterviewReadAccess(Interview i, AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        if (isHrOrSuperAdmin(role)) {
            return;
        }
        UUID uid = principal.getUser().getId();
        boolean isAssigned = i.getInterviewers().stream()
            .anyMatch(e -> e.getUser() != null && e.getUser().getId().equals(uid));
        if (isAssigned) {
            return;
        }
        if (role == Role.SENIOR_MANAGER) {
            enforceApplicationAccess(i.getJobApplication(), principal);
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to view this interview.");
    }

    private void publishInterviewEvent(
        RecruitmentLifecycleEvent.Kind kind,
        Interview interview,
        User actor,
        List<UUID> recipients
    ) {
        JobOpening job = interview.getJobApplication().getJobOpening();
        eventPublisher.publishEvent(new RecruitmentLifecycleEvent(
            kind,
            interview.getId(),
            "INTERVIEW",
            "Round " + interview.getInterviewRound() + " (" + job.getJobCode() + " " + job.getJobTitle() + ")",
            actor != null ? actor.getId() : null,
            actor != null ? actor.getEmail() : "System",
            recipients
        ));
    }

    private List<UUID> extractInterviewerUserIds(Set<Employee> interviewers) {
        return interviewers.stream()
            .filter(e -> e.getUser() != null)
            .map(e -> e.getUser().getId())
            .toList();
    }

    private User resolveUser(AuthUserPrincipal principal) {
        return userRepository.findById(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user not found."));
    }

    private void requireHrOrSuperAdmin(AuthUserPrincipal principal) {
        if (!isHrOrSuperAdmin(principal.getUser().getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only HR_ADMIN or SUPER_ADMIN may perform this recruitment action.");
        }
    }

    private boolean isHrOrSuperAdmin(Role role) {
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
    }
}
