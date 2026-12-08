package com.hrmspro.modules.recruitment.service;

import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.CandidateSource;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.dto.CandidateRequest;
import com.hrmspro.modules.recruitment.dto.CandidateResponse;
import com.hrmspro.modules.recruitment.dto.JobApplicationResponse;
import com.hrmspro.modules.recruitment.dto.JobOpeningRequest;
import com.hrmspro.modules.recruitment.dto.JobOpeningResponse;
import com.hrmspro.modules.recruitment.dto.JobOpeningStatusRequest;
import com.hrmspro.modules.recruitment.repository.CandidateRepository;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class RecruitmentJobService {

    private final JobOpeningRepository jobRepository;
    private final CandidateRepository candidateRepository;
    private final JobApplicationRepository applicationRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final ResumeStorageService resumeStorageService;
    private final RecruitmentMapper mapper;
    private final RecruitmentProperties properties;

    public RecruitmentJobService(
        JobOpeningRepository jobRepository,
        CandidateRepository candidateRepository,
        JobApplicationRepository applicationRepository,
        DepartmentRepository departmentRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        ResumeStorageService resumeStorageService,
        RecruitmentMapper mapper,
        RecruitmentProperties properties
    ) {
        this.jobRepository = jobRepository;
        this.candidateRepository = candidateRepository;
        this.applicationRepository = applicationRepository;
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.resumeStorageService = resumeStorageService;
        this.mapper = mapper;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public PageResponse<JobOpeningResponse> listJobs(
        String search,
        UUID departmentId,
        JobStatus status,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        Role role = principal.getUser().getRole();
        requireJobReadRole(role);
        UUID userId = principal.getUser().getId();
        boolean includeSalary = isHrOrSuperAdmin(role) || properties.isAllowManagerCompensationView();

        Specification<JobOpening> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (role == Role.SENIOR_MANAGER) {
                predicates.add(cb.or(
                    cb.equal(root.get("hiringManager").get("user").get("id"), userId),
                    cb.equal(root.get("department").get("departmentHead").get("id"), userId)
                ));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("jobTitle")), pattern),
                    cb.like(cb.lower(root.get("jobCode")), pattern),
                    cb.like(cb.lower(root.get("requiredSkills")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<JobOpening> result = jobRepository.findAll(spec, pageable);
        return PageResponse.from(
            result.map(j -> mapper.toJobResponse(j, applicationRepository.countByJobOpening_Id(j.getId()), includeSalary))
        );
    }

    @Transactional(readOnly = true)
    public JobOpeningResponse getJob(UUID id, AuthUserPrincipal principal) {
        JobOpening job = jobRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job opening not found."));
        enforceJobReadAccess(job, principal);
        boolean includeSalary = isHrOrSuperAdmin(principal.getUser().getRole()) || properties.isAllowManagerCompensationView();
        return mapper.toJobResponse(job, applicationRepository.countByJobOpening_Id(id), includeSalary);
    }

    @Transactional
    public JobOpeningResponse createJob(JobOpeningRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        String code = req.jobCode().trim().toUpperCase(Locale.ROOT);
        if (jobRepository.existsByJobCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Job code '" + code + "' already exists.");
        }
        validateJobRequest(req);

        Department dept = departmentRepository.findById(req.departmentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Department not found."));
        Employee hm = resolveOptionalEmployee(req.hiringManagerId(), "Hiring manager");
        Employee recruiter = resolveOptionalEmployee(req.recruiterId(), "Recruiter");
        User actor = resolveUser(principal);

        JobOpening job = new JobOpening();
        applyJobFields(job, code, req, dept, hm, recruiter);
        job.setFilledVacancies(0);
        job.setStatus(JobStatus.DRAFT);
        job.setCreatedBy(actor);
        JobOpening saved = jobRepository.save(job);
        return mapper.toJobResponse(jobRepository.findWithDetailsById(saved.getId()).orElse(saved), 0L, true);
    }

    @Transactional
    public JobOpeningResponse updateJob(UUID id, JobOpeningRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOpening job = jobRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job opening not found."));
        if (job.getStatus() == JobStatus.CLOSED || job.getStatus() == JobStatus.CANCELLED) {
            throw new ApiException(HttpStatus.CONFLICT, "Closed or cancelled job openings cannot be edited.");
        }
        String code = req.jobCode().trim().toUpperCase(Locale.ROOT);
        if (jobRepository.existsByJobCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Job code '" + code + "' already exists.");
        }
        if (req.numberOfVacancies() < job.getFilledVacancies()) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Vacancies cannot be reduced below already filled count (" + job.getFilledVacancies() + ")."
            );
        }
        validateJobRequest(req);
        Department dept = departmentRepository.findById(req.departmentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Department not found."));
        Employee hm = resolveOptionalEmployee(req.hiringManagerId(), "Hiring manager");
        Employee recruiter = resolveOptionalEmployee(req.recruiterId(), "Recruiter");

        applyJobFields(job, code, req, dept, hm, recruiter);
        JobOpening saved = jobRepository.save(job);
        return mapper.toJobResponse(saved, applicationRepository.countByJobOpening_Id(id), true);
    }

    @Transactional
    public JobOpeningResponse updateJobStatus(UUID id, JobOpeningStatusRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        JobOpening job = jobRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job opening not found."));

        JobStatus current = job.getStatus();
        JobStatus target = req.status();
        if (current == target) {
            return mapper.toJobResponse(job, applicationRepository.countByJobOpening_Id(id), true);
        }
        if (current == JobStatus.CANCELLED || (current == JobStatus.CLOSED && target != JobStatus.OPEN)) {
            throw new ApiException(HttpStatus.CONFLICT, "Invalid job status transition from " + current + " to " + target + ".");
        }
        if (target == JobStatus.OPEN && job.getApplicationDeadline() != null
            && job.getApplicationDeadline().isBefore(LocalDate.now(ZoneId.of(properties.getTimezone())))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Update the expired application deadline before publishing this job opening.");
        }

        job.setStatus(target);
        job.setStatusReason(req.reason() != null ? req.reason().trim() : null);
        if (target == JobStatus.OPEN && job.getPublishedAt() == null) {
            job.setPublishedAt(OffsetDateTime.now());
        }
        if (target == JobStatus.CLOSED || target == JobStatus.CANCELLED) {
            job.setClosedAt(OffsetDateTime.now());
        }
        JobOpening saved = jobRepository.save(job);
        return mapper.toJobResponse(saved, applicationRepository.countByJobOpening_Id(id), true);
    }

    @Transactional(readOnly = true)
    public PageResponse<JobApplicationResponse> listJobApplications(
        UUID jobId,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        JobOpening job = jobRepository.findWithDetailsById(jobId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job opening not found."));
        enforceJobReadAccess(job, principal);
        boolean includeSensitive = isHrOrSuperAdmin(principal.getUser().getRole());

        Specification<JobApplication> spec = (root, q, cb) -> cb.equal(root.get("jobOpening").get("id"), jobId);
        Pageable pageable = PageRequest.of(
            Math.max(0, page),
            Math.min(Math.max(1, size), 100),
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
        return PageResponse.from(applicationRepository.findAll(spec, pageable)
            .map(a -> mapper.toApplicationResponse(a, includeSensitive)));
    }

    @Transactional(readOnly = true)
    public PageResponse<CandidateResponse> listCandidates(
        String search,
        String skill,
        BigDecimal minExperience,
        CandidateSource source,
        boolean includeArchived,
        int page,
        int size,
        String sortBy,
        String sortDir,
        AuthUserPrincipal principal
    ) {
        requireHrOrSuperAdmin(principal);

        Specification<Candidate> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!includeArchived) {
                predicates.add(cb.isFalse(root.get("archived")));
            }
            if (source != null) {
                predicates.add(cb.equal(root.get("source"), source));
            }
            if (minExperience != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("totalExperience"), minExperience));
            }
            if (skill != null && !skill.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("skills")), "%" + skill.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("firstName")), pattern),
                    cb.like(cb.lower(root.get("lastName")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern),
                    cb.like(cb.lower(root.get("candidateCode")), pattern),
                    cb.like(cb.lower(root.get("skills")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        String resolvedSort = "experience".equalsIgnoreCase(sortBy) ? "totalExperience" : "createdAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by(dir, resolvedSort));
        return PageResponse.from(candidateRepository.findAll(spec, pageable).map(c -> mapper.toCandidateResponse(c, true)));
    }

    @Transactional
    public CandidateResponse createCandidate(CandidateRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String phone = req.phone().trim();
        if (candidateRepository.existsByEmailIgnoreCase(email)
            || !candidateRepository.findPotentialDuplicates(email, phone).isEmpty()) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "A candidate profile with matching email or phone already exists."
            );
        }
        String code = (req.candidateCode() != null && !req.candidateCode().isBlank())
            ? req.candidateCode().trim().toUpperCase(Locale.ROOT)
            : generateCandidateCode();
        if (candidateRepository.existsByCandidateCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Candidate code '" + code + "' already exists.");
        }
        validateCandidateFields(req);

        Candidate c = new Candidate();
        c.setCandidateCode(code);
        applyCandidateFields(c, email, phone, req);
        c.setArchived(false);
        return mapper.toCandidateResponse(candidateRepository.save(c), true);
    }

    @Transactional(readOnly = true)
    public CandidateResponse getCandidate(UUID id, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        Candidate c = candidateRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found."));
        return mapper.toCandidateResponse(c, true);
    }

    @Transactional
    public CandidateResponse updateCandidate(UUID id, CandidateRequest req, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        Candidate c = candidateRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found."));
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (candidateRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Another candidate already uses email '" + email + "'.");
        }
        validateCandidateFields(req);
        applyCandidateFields(c, email, req.phone().trim(), req);
        return mapper.toCandidateResponse(candidateRepository.save(c), true);
    }

    @Transactional
    public CandidateResponse archiveCandidate(UUID id, String reason, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        if (reason == null || reason.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Archive reason is required.");
        }
        Candidate c = candidateRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found."));
        c.setArchived(true);
        c.setArchivedAt(OffsetDateTime.now());
        c.setArchiveReason(reason.trim());
        return mapper.toCandidateResponse(candidateRepository.save(c), true);
    }

    @Transactional
    public CandidateResponse uploadResume(UUID candidateId, MultipartFile file, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        Candidate c = candidateRepository.findById(candidateId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found."));

        String oldKey = c.getResumeStorageKey();
        ResumeStorageService.StoredResume stored = resumeStorageService.storeResume(file);

        c.setResumeOriginalFilename(stored.originalFilename());
        c.setResumeStorageKey(stored.storageKey());
        c.setResumeContentType(stored.contentType());
        c.setResumeSizeBytes(stored.sizeBytes());
        c.setResumeUploadedAt(OffsetDateTime.now());
        c.setResumeScanNote(stored.scanNote());

        Candidate saved = candidateRepository.save(c);
        if (oldKey != null && !oldKey.equals(stored.storageKey())) {
            resumeStorageService.deleteSilently(oldKey);
        }
        return mapper.toCandidateResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResume(UUID candidateId, AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        Candidate c = candidateRepository.findById(candidateId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Candidate not found."));

        if (role == Role.EMPLOYEE) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Employees cannot download candidate resumes.");
        }
        if (role == Role.SENIOR_MANAGER) {
            UUID userId = principal.getUser().getId();
            boolean authorizedForCandidate = applicationRepository.findByCandidate_IdOrderByApplicationDateDescCreatedAtDesc(candidateId)
                .stream()
                .anyMatch(app -> {
                    JobOpening j = app.getJobOpening();
                    boolean hmMatch = j.getHiringManager() != null
                        && j.getHiringManager().getUser() != null
                        && j.getHiringManager().getUser().getId().equals(userId);
                    boolean deptMatch = j.getDepartment().getDepartmentHead() != null
                        && j.getDepartment().getDepartmentHead().getId().equals(userId);
                    return hmMatch || deptMatch;
                });
            if (!authorizedForCandidate) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to access resumes outside your assigned job openings.");
            }
        }

        byte[] bytes = resumeStorageService.loadResumeBytes(c.getResumeStorageKey());
        return new ResumeDownload(
            c.getResumeOriginalFilename() != null ? c.getResumeOriginalFilename() : (c.getCandidateCode() + "-resume.pdf"),
            c.getResumeContentType() != null ? c.getResumeContentType() : "application/pdf",
            bytes
        );
    }

    @Transactional(readOnly = true)
    public List<JobApplicationResponse> listCandidateApplications(UUID candidateId, AuthUserPrincipal principal) {
        requireHrOrSuperAdmin(principal);
        if (!candidateRepository.existsById(candidateId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Candidate not found.");
        }
        return applicationRepository.findByCandidate_IdOrderByApplicationDateDescCreatedAtDesc(candidateId)
            .stream()
            .map(a -> mapper.toApplicationResponse(a, true))
            .toList();
    }

    private void validateJobRequest(JobOpeningRequest req) {
        if (req.minimumExperience().compareTo(req.maximumExperience()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "minimumExperience cannot exceed maximumExperience.");
        }
        if (req.salaryRangeMinimum() != null && req.salaryRangeMaximum() != null
            && req.salaryRangeMinimum().compareTo(req.salaryRangeMaximum()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "salaryRangeMinimum cannot exceed salaryRangeMaximum.");
        }
        if (req.applicationDeadline() != null
            && req.applicationDeadline().isBefore(LocalDate.now(ZoneId.of(properties.getTimezone())))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Application deadline cannot be in the past.");
        }
    }

    private void applyJobFields(
        JobOpening j,
        String code,
        JobOpeningRequest req,
        Department dept,
        Employee hm,
        Employee recruiter
    ) {
        j.setJobCode(code);
        j.setJobTitle(req.jobTitle().trim());
        j.setDepartment(dept);
        j.setDesignation(req.designation().trim());
        j.setEmploymentType(req.employmentType());
        j.setWorkLocation(req.workLocation().trim());
        j.setWorkMode(req.workMode());
        j.setNumberOfVacancies(req.numberOfVacancies());
        j.setMinimumExperience(req.minimumExperience());
        j.setMaximumExperience(req.maximumExperience());
        j.setRequiredSkills(req.requiredSkills().trim());
        j.setQualifications(req.qualifications() != null ? req.qualifications().trim() : null);
        j.setJobDescription(req.jobDescription().trim());
        j.setResponsibilities(req.responsibilities() != null ? req.responsibilities().trim() : null);
        j.setSalaryRangeMinimum(req.salaryRangeMinimum());
        j.setSalaryRangeMaximum(req.salaryRangeMaximum());
        j.setCurrency(
            req.currency() != null && !req.currency().isBlank()
                ? req.currency().trim().toUpperCase(Locale.ROOT)
                : properties.getDefaultCurrency()
        );
        j.setHiringManager(hm);
        j.setRecruiter(recruiter);
        j.setApplicationDeadline(req.applicationDeadline());
    }

    private void validateCandidateFields(CandidateRequest req) {
        if (req.relevantExperience().compareTo(req.totalExperience()) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "relevantExperience cannot exceed totalExperience.");
        }
    }

    private void applyCandidateFields(Candidate c, String email, String phone, CandidateRequest req) {
        c.setFirstName(req.firstName().trim());
        c.setLastName(req.lastName().trim());
        c.setEmail(email);
        c.setPhone(phone);
        c.setCurrentLocation(req.currentLocation() != null ? req.currentLocation().trim() : null);
        c.setCurrentCompany(req.currentCompany() != null ? req.currentCompany().trim() : null);
        c.setCurrentDesignation(req.currentDesignation() != null ? req.currentDesignation().trim() : null);
        c.setTotalExperience(req.totalExperience());
        c.setRelevantExperience(req.relevantExperience());
        c.setSkills(req.skills().trim());
        c.setQualifications(req.qualifications() != null ? req.qualifications().trim() : null);
        c.setNoticePeriodDays(req.noticePeriodDays());
        c.setExpectedSalary(req.expectedSalary());
        c.setCurrency(
            req.currency() != null && !req.currency().isBlank()
                ? req.currency().trim().toUpperCase(Locale.ROOT)
                : properties.getDefaultCurrency()
        );
        c.setSource(req.source());
    }

    private String generateCandidateCode() {
        long base = candidateRepository.count() + 1;
        String candidateCode = "CAN-" + String.format("%04d", base);
        while (candidateRepository.existsByCandidateCodeIgnoreCase(candidateCode)) {
            base++;
            candidateCode = "CAN-" + String.format("%04d", base);
        }
        return candidateCode;
    }

    private Employee resolveOptionalEmployee(UUID empId, String label) {
        if (empId == null) {
            return null;
        }
        return employeeRepository.findWithDetailsById(empId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, label + " employee not found."));
    }

    private User resolveUser(AuthUserPrincipal principal) {
        return userRepository.findById(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Authenticated user not found."));
    }

    private void requireJobReadRole(Role role) {
        if (role != Role.SUPER_ADMIN && role != Role.HR_ADMIN && role != Role.SENIOR_MANAGER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to access recruitment job openings.");
        }
    }

    private void requireHrOrSuperAdmin(AuthUserPrincipal principal) {
        if (!isHrOrSuperAdmin(principal.getUser().getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only HR_ADMIN or SUPER_ADMIN may perform this recruitment operation.");
        }
    }

    private void enforceJobReadAccess(JobOpening job, AuthUserPrincipal principal) {
        Role role = principal.getUser().getRole();
        if (isHrOrSuperAdmin(role)) {
            return;
        }
        if (role == Role.SENIOR_MANAGER) {
            UUID uid = principal.getUser().getId();
            boolean hmMatch = job.getHiringManager() != null
                && job.getHiringManager().getUser() != null
                && job.getHiringManager().getUser().getId().equals(uid);
            boolean deptMatch = job.getDepartment().getDepartmentHead() != null
                && job.getDepartment().getDepartmentHead().getId().equals(uid);
            if (hmMatch || deptMatch) {
                return;
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to access this job opening.");
    }

    private boolean isHrOrSuperAdmin(Role role) {
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
    }

    public record ResumeDownload(String filename, String contentType, byte[] bytes) {
    }
}
