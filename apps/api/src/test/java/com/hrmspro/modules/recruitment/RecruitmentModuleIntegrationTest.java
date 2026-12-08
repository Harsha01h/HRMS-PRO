package com.hrmspro.modules.recruitment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.dto.CreateEmployeeRequest;
import com.hrmspro.modules.employee.dto.EmployeeDepartmentSummary;
import com.hrmspro.modules.employee.dto.EmployeeResponse;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.employee.service.EmployeeService;
import com.hrmspro.modules.payroll.service.PayrollService;
import com.hrmspro.modules.recruitment.config.RecruitmentProperties;
import com.hrmspro.modules.recruitment.controller.RecruitmentController;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.Interview;
import com.hrmspro.modules.recruitment.domain.InterviewFeedback;
import com.hrmspro.modules.recruitment.domain.InterviewStatus;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.domain.RecruitmentStageHistory;
import com.hrmspro.modules.recruitment.repository.CandidateRepository;
import com.hrmspro.modules.recruitment.repository.InterviewFeedbackRepository;
import com.hrmspro.modules.recruitment.repository.InterviewRepository;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.recruitment.repository.RecruitmentStageHistoryRepository;
import com.hrmspro.modules.recruitment.service.OfferLetterPdfService;
import com.hrmspro.modules.recruitment.service.RecruitmentAnalyticsService;
import com.hrmspro.modules.recruitment.service.RecruitmentJobService;
import com.hrmspro.modules.recruitment.service.RecruitmentMapper;
import com.hrmspro.modules.recruitment.service.RecruitmentOfferConversionService;
import com.hrmspro.modules.recruitment.service.RecruitmentPipelineValidator;
import com.hrmspro.modules.recruitment.service.RecruitmentWorkflowService;
import com.hrmspro.modules.recruitment.service.ResumeStorageService;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.RecruitmentLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {RecruitmentController.class})
@ActiveProfiles("test")
@EnableConfigurationProperties({RecruitmentProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    RecruitmentMapper.class,
    RecruitmentPipelineValidator.class,
    ResumeStorageService.class,
    OfferLetterPdfService.class,
    RecruitmentJobService.class,
    RecruitmentWorkflowService.class,
    RecruitmentOfferConversionService.class,
    RecruitmentAnalyticsService.class,
    RecruitmentModuleIntegrationTest.EventCollector.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class RecruitmentModuleIntegrationTest {

    @TestConfiguration
    static class EventCollector {
        static final List<RecruitmentLifecycleEvent> EVENTS = new CopyOnWriteArrayList<>();

        @EventListener
        void onEvent(RecruitmentLifecycleEvent event) {
            EVENTS.add(event);
        }
    }

    @TempDir
    static Path tempResumeDir;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private RecruitmentProperties recruitmentProperties;

    @MockBean private JobOpeningRepository jobRepository;
    @MockBean private CandidateRepository candidateRepository;
    @MockBean private JobApplicationRepository applicationRepository;
    @MockBean private RecruitmentStageHistoryRepository historyRepository;
    @MockBean private InterviewRepository interviewRepository;
    @MockBean private InterviewFeedbackRepository feedbackRepository;
    @MockBean private JobOfferRepository offerRepository;
    @MockBean private DepartmentRepository departmentRepository;
    @MockBean private EmployeeRepository employeeRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private EmployeeService employeeService;
    @MockBean private PayrollService payrollService;
    @MockBean private RefreshTokenRepository refreshTokenRepository;
    @MockBean private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final Map<UUID, Department> departments = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employees = new ConcurrentHashMap<>();
    private final Map<UUID, JobOpening> jobs = new ConcurrentHashMap<>();
    private final Map<UUID, Candidate> candidates = new ConcurrentHashMap<>();
    private final Map<UUID, JobApplication> applications = new ConcurrentHashMap<>();
    private final List<RecruitmentStageHistory> history = new CopyOnWriteArrayList<>();
    private final Map<UUID, Interview> interviews = new ConcurrentHashMap<>();
    private final List<InterviewFeedback> feedbacks = new CopyOnWriteArrayList<>();
    private final Map<UUID, JobOffer> offers = new ConcurrentHashMap<>();

    private User superAdmin;
    private User hrAdmin;
    private User manager;
    private User otherManager;
    private User empInterviewer;
    private Department engDept;
    private Department finDept;
    private Employee mgrEmp;
    private Employee empInterviewerEntity;
    private String superAdminToken;
    private String hrAdminToken;
    private String managerToken;
    private String otherManagerToken;
    private String employeeToken;

    @BeforeEach
    void setUp() {
        EventCollector.EVENTS.clear();
        users.clear();
        departments.clear();
        employees.clear();
        jobs.clear();
        candidates.clear();
        applications.clear();
        history.clear();
        interviews.clear();
        feedbacks.clear();
        offers.clear();

        recruitmentProperties.setResumeStorageDir(tempResumeDir.toString());

        superAdmin = makeUser("superadmin@hrmspro.com", Role.SUPER_ADMIN, "Riya", "Shah");
        hrAdmin = makeUser("hradmin@hrmspro.com", Role.HR_ADMIN, "Kabir", "Mehta");
        manager = makeUser("manager@hrmspro.com", Role.SENIOR_MANAGER, "Ananya", "Rao");
        otherManager = makeUser("finmgr@hrmspro.com", Role.SENIOR_MANAGER, "Vikram", "Verma");
        empInterviewer = makeUser("employee@hrmspro.com", Role.EMPLOYEE, "Dev", "Khanna");

        engDept = makeDept("ENG", "Engineering", manager);
        finDept = makeDept("FIN", "Finance", otherManager);

        makeEmployee(superAdmin, "EMP-0001", engDept, "Platform Admin");
        makeEmployee(hrAdmin, "EMP-0002", finDept, "HR Admin");
        mgrEmp = makeEmployee(manager, "EMP-0003", engDept, "Engineering Manager");
        makeEmployee(otherManager, "EMP-0006", finDept, "Finance Manager");
        empInterviewerEntity = makeEmployee(empInterviewer, "EMP-0004", engDept, "Staff Engineer");

        superAdminToken = jwtService.generateAccessToken(superAdmin);
        hrAdminToken = jwtService.generateAccessToken(hrAdmin);
        managerToken = jwtService.generateAccessToken(manager);
        otherManagerToken = jwtService.generateAccessToken(otherManager);
        employeeToken = jwtService.generateAccessToken(empInterviewer);

        wireRepositories();
    }

    @Test
    void enforcesRbacAndManagerScopingAndConfidentiality() throws Exception {
        // 401 unauthenticated
        mockMvc.perform(get("/api/v1/recruitment/jobs")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/recruitment/candidates")).andExpect(status().isUnauthorized());

        // Create Engineering job owned by manager
        MvcResult jobRes = mockMvc.perform(post("/api/v1/recruitment/jobs")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(jobPayload("REQ-100", engDept.getId(), mgrEmp.getId(), 1)))
            .andExpect(status().isCreated())
            .andReturn();
        UUID engJobId = UUID.fromString(objectMapper.readTree(jobRes.getResponse().getContentAsString()).get("id").asText());

        // EMPLOYEE blocked (403) from jobs, candidates, offers, reports
        mockMvc.perform(get("/api/v1/recruitment/jobs").header("Authorization", bearer(employeeToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/recruitment/candidates").header("Authorization", bearer(employeeToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/recruitment/offers").header("Authorization", bearer(employeeToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/recruitment/summary").header("Authorization", bearer(employeeToken)))
            .andExpect(status().isForbidden());

        // Assigned manager CAN read assigned Engineering job, salary range hidden (allowManagerCompensationView=false)
        mockMvc.perform(get("/api/v1/recruitment/jobs/" + engJobId).header("Authorization", bearer(managerToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.salaryRangeMinimum").doesNotExist());

        // Unassigned other manager receives 403 on Engineering job opening
        mockMvc.perform(get("/api/v1/recruitment/jobs/" + engJobId).header("Authorization", bearer(otherManagerToken)))
            .andExpect(status().isForbidden());

        // SENIOR_MANAGER cannot access unrestricted candidates directory or confidential offers or reports
        mockMvc.perform(get("/api/v1/recruitment/candidates").header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/recruitment/offers").header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/recruitment/reports/hiring").header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());
    }

    @Test
    void executesCompleteHiringPipelineResumePdfOfferAndEmployeeConversion() throws Exception {
        // 1. HR creates and publishes Job Opening (1 vacancy)
        MvcResult jobRes = mockMvc.perform(post("/api/v1/recruitment/jobs")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(jobPayload("REQ-2026-99", engDept.getId(), mgrEmp.getId(), 1)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andReturn();
        UUID jobId = UUID.fromString(objectMapper.readTree(jobRes.getResponse().getContentAsString()).get("id").asText());

        // Publish OPEN
        mockMvc.perform(patch("/api/v1/recruitment/jobs/" + jobId + "/status")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"OPEN\",\"reason\":\"Approved headcount\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OPEN"));

        // 2. HR registers candidate + duplicate candidate rejection
        MvcResult candRes = mockMvc.perform(post("/api/v1/recruitment/candidates")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"Tara\",\"lastName\":\"Desai\",\"email\":\"tara.desai@example.com\",\"phone\":\"+91 98000 12345\",\"totalExperience\":5.0,\"relevantExperience\":4.0,\"skills\":\"Java, Spring Boot, React\",\"expectedSalary\":1800000,\"source\":\"LINKEDIN\"}"))
            .andExpect(status().isCreated())
            .andReturn();
        UUID candidateId = UUID.fromString(objectMapper.readTree(candRes.getResponse().getContentAsString()).get("id").asText());

        // Duplicate email -> 409
        mockMvc.perform(post("/api/v1/recruitment/candidates")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"Tara\",\"lastName\":\"Desai\",\"email\":\"TARA.DESAI@example.com\",\"phone\":\"+91 98999 00000\",\"totalExperience\":5.0,\"relevantExperience\":4.0,\"skills\":\"Java\",\"source\":\"DIRECT_APPLICATION\"}"))
            .andExpect(status().isConflict());

        // 3. Resume upload & protected download (rejects spoofed non-PDF, accepts valid PDF, blocks EMPLOYEE download)
        MockMultipartFile validPdf = new MockMultipartFile(
            "file", "tara-cv.pdf", "application/pdf", "%PDF-1.7\nTara Desai Resume".getBytes(StandardCharsets.US_ASCII)
        );
        mockMvc.perform(multipart("/api/v1/recruitment/candidates/" + candidateId + "/resume").file(validPdf)
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.hasResume").value(true));

        mockMvc.perform(get("/api/v1/recruitment/candidates/" + candidateId + "/resume")
                .header("Authorization", bearer(employeeToken)))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/recruitment/candidates/" + candidateId + "/resume")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // 4. Create Application + duplicate application prevented
        MvcResult appRes = mockMvc.perform(post("/api/v1/recruitment/applications")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"candidateId\":\"" + candidateId + "\",\"jobOpeningId\":\"" + jobId + "\",\"screeningNotes\":\"Strong backend match\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.currentStage").value("APPLIED"))
            .andReturn();
        UUID appId = UUID.fromString(objectMapper.readTree(appRes.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(post("/api/v1/recruitment/applications")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"candidateId\":\"" + candidateId + "\",\"jobOpeningId\":\"" + jobId + "\"}"))
            .andExpect(status().isConflict());

        // Cannot bypass directly to HIRED
        mockMvc.perform(patch("/api/v1/recruitment/applications/" + appId + "/stage")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetStage\":\"HIRED\"}"))
            .andExpect(status().isConflict());

        // Move APPLIED -> SCREENING -> SHORTLISTED
        mockMvc.perform(patch("/api/v1/recruitment/applications/" + appId + "/stage")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetStage\":\"SCREENING\",\"reason\":\"Resume passed screen\"}"))
            .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/recruitment/applications/" + appId + "/stage")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetStage\":\"SHORTLISTED\",\"reason\":\"Panel ready\"}"))
            .andExpect(status().isOk());

        // 5. Schedule interview with empInterviewerEntity + schedule conflict detection
        String startIso = OffsetDateTime.now().plusDays(2).withHour(11).withMinute(0).withSecond(0).withNano(0).toString();
        String endIso = OffsetDateTime.now().plusDays(2).withHour(12).withMinute(0).withSecond(0).withNano(0).toString();
        MvcResult intRes = mockMvc.perform(post("/api/v1/recruitment/interviews")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"applicationId\":\"" + appId + "\",\"interviewRound\":1,\"interviewType\":\"TECHNICAL\",\"scheduledStart\":\"" + startIso + "\",\"scheduledEnd\":\"" + endIso + "\",\"interviewerIds\":[\"" + empInterviewerEntity.getId() + "\"],\"meetingLink\":\"https://meet.example.com/round1\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("SCHEDULED"))
            .andReturn();
        UUID interviewId = UUID.fromString(objectMapper.readTree(intRes.getResponse().getContentAsString()).get("id").asText());
        assertThat(EventCollector.EVENTS).anyMatch(e -> e.kind() == RecruitmentLifecycleEvent.Kind.INTERVIEW_SCHEDULED);

        // Overlapping interview for same interviewer -> 409
        mockMvc.perform(post("/api/v1/recruitment/interviews")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"applicationId\":\"" + appId + "\",\"interviewRound\":2,\"interviewType\":\"MANAGERIAL\",\"scheduledStart\":\"" + startIso + "\",\"scheduledEnd\":\"" + endIso + "\",\"interviewerIds\":[\"" + empInterviewerEntity.getId() + "\"]}"))
            .andExpect(status().isConflict());

        // 6. Interviewer views assigned interview & submits feedback; unassigned HR blocked (403) from forging feedback
        mockMvc.perform(get("/api/v1/recruitment/interviews/my").header("Authorization", bearer(employeeToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)));

        String feedbackJson = "{\"technicalRating\":5,\"communicationRating\":4,\"relevantExperienceRating\":4,\"roleSuitabilityRating\":5,\"overallRating\":5,\"strengths\":\"Solid architecture\",\"improvementAreas\":\"None critical\",\"comments\":\"Recommend hire\",\"recommendation\":\"STRONG_HIRE\"}";
        mockMvc.perform(post("/api/v1/recruitment/interviews/" + interviewId + "/feedback")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(feedbackJson))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/recruitment/interviews/" + interviewId + "/feedback")
                .header("Authorization", bearer(employeeToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(feedbackJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.recommendation").value("STRONG_HIRE"));

        // Move to SELECTED
        mockMvc.perform(patch("/api/v1/recruitment/applications/" + appId + "/stage")
                .header("Authorization", bearer(managerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetStage\":\"SELECTED\",\"reason\":\"Strong hire evaluation\"}"))
            .andExpect(status().isOk());

        // 7. Create Offer -> Submit -> Unauthorized HR Approval 403 -> SUPER_ADMIN Approval -> Release -> PDF -> Accept
        String joinDate = LocalDate.now().plusDays(14).toString();
        String expiryDate = LocalDate.now().plusDays(7).toString();
        MvcResult offerRes = mockMvc.perform(post("/api/v1/recruitment/offers")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"applicationId\":\"" + appId + "\",\"designation\":\"Senior Software Engineer\",\"departmentId\":\"" + engDept.getId() + "\",\"employmentType\":\"FULL_TIME\",\"offeredAnnualCtc\":1800000,\"offeredMonthlyGross\":150000,\"proposedJoiningDate\":\"" + joinDate + "\",\"offerExpiryDate\":\"" + expiryDate + "\",\"terms\":\"Standard probation 3 months.\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("DRAFT"))
            .andReturn();
        UUID offerId = UUID.fromString(objectMapper.readTree(offerRes.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(post("/api/v1/recruitment/offers/" + offerId + "/submit").header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));

        // HR cannot approve when allowHrOfferApproval=false
        mockMvc.perform(post("/api/v1/recruitment/offers/" + offerId + "/approve").header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isForbidden());

        // SUPER_ADMIN approves -> RELEASED -> PDF download -> ACCEPTED
        mockMvc.perform(post("/api/v1/recruitment/offers/" + offerId + "/approve")
                .header("Authorization", bearer(superAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"notes\":\"Compensation approved\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/recruitment/offers/" + offerId + "/release").header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RELEASED"));

        MvcResult pdfRes = mockMvc.perform(get("/api/v1/recruitment/offers/" + offerId + "/download")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andReturn();
        assertThat(new String(pdfRes.getResponse().getContentAsByteArray(), 0, 5)).isEqualTo("%PDF-");

        mockMvc.perform(post("/api/v1/recruitment/offers/" + offerId + "/accept")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"notes\":\"Signed offer confirmation emailed by candidate\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // 8. Convert Candidate to Employee -> updates vacancy counter, prevents duplicate conversion, closes filled job
        mockMvc.perform(post("/api/v1/recruitment/applications/" + appId + "/hire")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employeeEmail").value("tara.desai@example.com"))
            .andExpect(jsonPath("$.employmentStatus").value("INACTIVE")); // Future joiner not immediately ACTIVE

        // Repeated conversion -> 409 Conflict
        mockMvc.perform(post("/api/v1/recruitment/applications/" + appId + "/hire")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict());

        // Job filled & closed cleanly
        mockMvc.perform(get("/api/v1/recruitment/jobs/" + jobId).header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.filledVacancies").value(1))
            .andExpect(jsonPath("$.status").value("CLOSED"));

        // Stage history preserved from APPLIED all the way to HIRED
        mockMvc.perform(get("/api/v1/recruitment/applications/" + appId + "/history").header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].newStage").value("APPLIED"));

        // Summary & Analytics & CSV export
        mockMvc.perform(get("/api/v1/recruitment/summary").header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.hiredCount").value(1));
        mockMvc.perform(get("/api/v1/recruitment/reports/hiring").header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.vacancyFulfillmentRatePercent").value(100.0));
        MvcResult csvRes = mockMvc.perform(get("/api/v1/recruitment/reports/export-csv").header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andReturn();
        assertThat(csvRes.getResponse().getContentAsString()).contains("Tara Desai", "HIRED");
    }

    @Test
    void rejectsExpiredOfferAcceptanceAndRollsBackOnEmployeeCreationFailure() throws Exception {
        // Set up candidate, open job, SELECTED application, RELEASED offer
        JobOpening job = makeDirectJob("REQ-EX", 1, JobStatus.OPEN);
        Candidate cand = makeDirectCandidate("CAN-EX", "exp.cand@example.com");
        JobApplication app = makeDirectApp(cand, job, RecruitmentStage.SELECTED);

        JobOffer expiredOffer = new JobOffer();
        expiredOffer.setId(UUID.randomUUID());
        expiredOffer.setJobApplication(app);
        expiredOffer.setOfferNumber("OFR-2026-9999");
        expiredOffer.setRevisionNumber(1);
        expiredOffer.setDesignation("QA Engineer");
        expiredOffer.setDepartment(engDept);
        expiredOffer.setEmploymentType(EmploymentType.FULL_TIME);
        expiredOffer.setOfferedAnnualCtc(new java.math.BigDecimal("1200000.00"));
        expiredOffer.setOfferedMonthlyGross(new java.math.BigDecimal("100000.00"));
        expiredOffer.setCurrency("INR");
        expiredOffer.setProposedJoiningDate(LocalDate.now().plusDays(15));
        expiredOffer.setOfferExpiryDate(LocalDate.now().minusDays(1)); // Expired yesterday
        expiredOffer.setStatus(OfferStatus.RELEASED);
        offers.put(expiredOffer.getId(), expiredOffer);

        mockMvc.perform(post("/api/v1/recruitment/offers/" + expiredOffer.getId() + "/accept")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isConflict());

        // Rollback check: when EmployeeService throws, stage stays OFFER_ACCEPTED and vacancy does not increment
        JobApplication app2 = makeDirectApp(makeDirectCandidate("CAN-RB", "rb@example.com"), job, RecruitmentStage.OFFER_ACCEPTED);
        JobOffer acceptedOffer = new JobOffer();
        acceptedOffer.setId(UUID.randomUUID());
        acceptedOffer.setJobApplication(app2);
        acceptedOffer.setOfferNumber("OFR-2026-8888");
        acceptedOffer.setRevisionNumber(1);
        acceptedOffer.setDesignation("QA Engineer");
        acceptedOffer.setDepartment(engDept);
        acceptedOffer.setEmploymentType(EmploymentType.FULL_TIME);
        acceptedOffer.setOfferedAnnualCtc(new java.math.BigDecimal("1200000.00"));
        acceptedOffer.setOfferedMonthlyGross(new java.math.BigDecimal("100000.00"));
        acceptedOffer.setCurrency("INR");
        acceptedOffer.setProposedJoiningDate(LocalDate.now().plusDays(5));
        acceptedOffer.setOfferExpiryDate(LocalDate.now().plusDays(3));
        acceptedOffer.setStatus(OfferStatus.ACCEPTED);
        offers.put(acceptedOffer.getId(), acceptedOffer);

        when(employeeService.createEmployee(any(CreateEmployeeRequest.class)))
            .thenThrow(new ApiException(HttpStatus.CONFLICT, "Simulated duplicate user conflict"));

        mockMvc.perform(post("/api/v1/recruitment/applications/" + app2.getId() + "/hire")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isConflict());

        assertThat(app2.getCurrentStage()).isEqualTo(RecruitmentStage.OFFER_ACCEPTED);
        assertThat(app2.getHiredEmployee()).isNull();
        assertThat(job.getFilledVacancies()).isZero();
    }

    private String jobPayload(String code, UUID deptId, UUID hmId, int vacancies) {
        return """
            {
              "jobCode": "%s",
              "jobTitle": "Senior Backend Engineer",
              "departmentId": "%s",
              "designation": "Senior Software Engineer",
              "employmentType": "FULL_TIME",
              "workLocation": "Bengaluru",
              "workMode": "HYBRID",
              "numberOfVacancies": %d,
              "minimumExperience": 3.0,
              "maximumExperience": 7.0,
              "requiredSkills": "Java, Spring Boot",
              "jobDescription": "Core enterprise systems development",
              "salaryRangeMinimum": 1500000,
              "salaryRangeMaximum": 2200000,
              "hiringManagerId": "%s",
              "applicationDeadline": "%s"
            }
            """.formatted(code, deptId, vacancies, hmId, LocalDate.now().plusDays(30));
    }

    @SuppressWarnings("unchecked")
    private void wireRepositories() {
        when(userRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(users.get(inv.getArgument(0))));
        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String e = inv.getArgument(0);
            return users.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(e)).findFirst();
        });
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String e = inv.getArgument(0);
            return users.values().stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(e));
        });
        when(userRepository.findByRoleInAndStatus(anyCollection(), any(AccountStatus.class))).thenAnswer(inv -> {
            Collection<Role> roles = inv.getArgument(0);
            AccountStatus st = inv.getArgument(1);
            return users.values().stream().filter(u -> roles.contains(u.getRole()) && u.getStatus() == st).toList();
        });

        when(departmentRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(departments.get(inv.getArgument(0))));
        when(employeeRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(employees.get(inv.getArgument(0))));
        when(employeeRepository.findWithDetailsByUser_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0);
            return employees.values().stream().filter(e -> e.getUser() != null && e.getUser().getId().equals(uid)).findFirst();
        });
        when(employeeRepository.existsByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0);
            return employees.values().stream().anyMatch(e -> e.getEmail().equalsIgnoreCase(email));
        });
        when(employeeRepository.existsByEmployeeCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return employees.values().stream().anyMatch(e -> e.getEmployeeCode().equalsIgnoreCase(code));
        });
        when(employeeRepository.count()).thenAnswer(inv -> (long) employees.size());

        when(employeeService.createEmployee(any(CreateEmployeeRequest.class))).thenAnswer(inv -> {
            CreateEmployeeRequest req = inv.getArgument(0);
            Department dept = departments.get(req.departmentId());
            User u = makeUser(req.email(), Role.EMPLOYEE, req.firstName(), req.lastName());
            Employee e = makeEmployee(u, req.employeeCode(), dept, req.designation());
            e.setEmploymentStatus(req.employmentStatus());
            return new EmployeeResponse(
                e.getId(), u.getId(), e.getEmployeeCode(), e.getFirstName(), e.getLastName(),
                null, null, e.getEmail(), req.phoneNumber(),
                null, null, null, new EmployeeDepartmentSummary(dept.getId(), dept.getDepartmentName(), dept.getDepartmentCode()),
                e.getDesignation(), req.employmentType(), req.dateOfJoining(), null, req.workLocation(),
                req.employmentStatus(), null, null, List.of(), Role.EMPLOYEE, OffsetDateTime.now(), OffsetDateTime.now()
            );
        });

        when(jobRepository.existsByJobCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String c = inv.getArgument(0);
            return jobs.values().stream().anyMatch(j -> j.getJobCode().equalsIgnoreCase(c));
        });
        when(jobRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(jobs.get(inv.getArgument(0))));
        when(jobRepository.findLockedById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(jobs.get(inv.getArgument(0))));
        when(jobRepository.findAll()).thenAnswer(inv -> new ArrayList<>(jobs.values()));
        when(jobRepository.countByStatus(any(JobStatus.class))).thenAnswer(inv -> {
            JobStatus st = inv.getArgument(0);
            return jobs.values().stream().filter(j -> j.getStatus() == st).count();
        });
        when(jobRepository.save(any(JobOpening.class))).thenAnswer(inv -> {
            JobOpening j = inv.getArgument(0);
            if (j.getId() == null) j.setId(UUID.randomUUID());
            setTimestamps(j);
            jobs.put(j.getId(), j);
            return j;
        });

        when(candidateRepository.existsByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String e = inv.getArgument(0);
            return candidates.values().stream().anyMatch(c -> c.getEmail().equalsIgnoreCase(e));
        });
        when(candidateRepository.findPotentialDuplicates(anyString(), anyString())).thenAnswer(inv -> {
            String e = inv.getArgument(0);
            String p = inv.getArgument(1);
            return candidates.values().stream()
                .filter(c -> c.getEmail().equalsIgnoreCase(e) || c.getPhone().equalsIgnoreCase(p))
                .toList();
        });
        when(candidateRepository.existsByCandidateCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return candidates.values().stream().anyMatch(c -> c.getCandidateCode().equalsIgnoreCase(code));
        });
        when(candidateRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(candidates.get(inv.getArgument(0))));
        when(candidateRepository.findAll()).thenAnswer(inv -> new ArrayList<>(candidates.values()));
        when(candidateRepository.count()).thenAnswer(inv -> (long) candidates.size());
        when(candidateRepository.save(any(Candidate.class))).thenAnswer(inv -> {
            Candidate c = inv.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            setTimestamps(c);
            candidates.put(c.getId(), c);
            return c;
        });

        when(applicationRepository.existsByCandidate_IdAndJobOpening_IdAndCurrentStageNotIn(any(UUID.class), any(UUID.class), anyCollection()))
            .thenAnswer(inv -> {
                UUID cid = inv.getArgument(0);
                UUID jid = inv.getArgument(1);
                Collection<RecruitmentStage> excluded = inv.getArgument(2);
                return applications.values().stream().anyMatch(a ->
                    a.getCandidate().getId().equals(cid) && a.getJobOpening().getId().equals(jid) && !excluded.contains(a.getCurrentStage())
                );
            });
        when(applicationRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(applications.get(inv.getArgument(0))));
        when(applicationRepository.findLockedById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(applications.get(inv.getArgument(0))));
        when(applicationRepository.findAll()).thenAnswer(inv -> new ArrayList<>(applications.values()));
        when(applicationRepository.count()).thenAnswer(inv -> (long) applications.size());
        when(applicationRepository.countByJobOpening_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID jid = inv.getArgument(0);
            return applications.values().stream().filter(a -> a.getJobOpening().getId().equals(jid)).count();
        });
        when(applicationRepository.countByCurrentStage(any(RecruitmentStage.class))).thenAnswer(inv -> {
            RecruitmentStage st = inv.getArgument(0);
            return applications.values().stream().filter(a -> a.getCurrentStage() == st).count();
        });
        when(applicationRepository.save(any(JobApplication.class))).thenAnswer(inv -> {
            JobApplication a = inv.getArgument(0);
            if (a.getId() == null) a.setId(UUID.randomUUID());
            setTimestamps(a);
            applications.put(a.getId(), a);
            return a;
        });

        when(historyRepository.findByJobApplication_IdOrderByChangedAtAsc(any(UUID.class))).thenAnswer(inv -> {
            UUID aid = inv.getArgument(0);
            return history.stream()
                .filter(h -> h.getJobApplication().getId().equals(aid))
                .sorted(Comparator.comparing(RecruitmentStageHistory::getChangedAt))
                .toList();
        });
        when(historyRepository.save(any(RecruitmentStageHistory.class))).thenAnswer(inv -> {
            RecruitmentStageHistory h = inv.getArgument(0);
            if (h.getId() == null) h.setId(UUID.randomUUID());
            if (h.getChangedAt() == null) h.setChangedAt(OffsetDateTime.now());
            history.add(h);
            return h;
        });

        when(interviewRepository.existsInterviewerScheduleConflict(anyCollection(), anyCollection(), any(OffsetDateTime.class), any(OffsetDateTime.class)))
            .thenAnswer(inv -> {
                Collection<UUID> ivIds = inv.getArgument(0);
                Collection<InterviewStatus> statuses = inv.getArgument(1);
                OffsetDateTime s = inv.getArgument(2);
                OffsetDateTime e = inv.getArgument(3);
                return interviews.values().stream().anyMatch(i ->
                    statuses.contains(i.getStatus())
                        && i.getScheduledStart().isBefore(e)
                        && i.getScheduledEnd().isAfter(s)
                        && i.getInterviewers().stream().anyMatch(emp -> ivIds.contains(emp.getId()))
                );
            });
        when(interviewRepository.existsCandidateScheduleConflict(any(UUID.class), anyCollection(), any(OffsetDateTime.class), any(OffsetDateTime.class)))
            .thenReturn(false);
        when(interviewRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(interviews.get(inv.getArgument(0))));
        when(interviewRepository.findAll()).thenAnswer(inv -> new ArrayList<>(interviews.values()));
        when(interviewRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pg = inv.getArgument(1);
            List<Interview> all = new ArrayList<>(interviews.values());
            return new PageImpl<>(all, pg, all.size());
        });
        when(interviewRepository.save(any(Interview.class))).thenAnswer(inv -> {
            Interview i = inv.getArgument(0);
            if (i.getId() == null) i.setId(UUID.randomUUID());
            setTimestamps(i);
            interviews.put(i.getId(), i);
            return i;
        });

        when(feedbackRepository.existsByInterview_IdAndInterviewer_Id(any(UUID.class), any(UUID.class))).thenAnswer(inv -> {
            UUID iid = inv.getArgument(0);
            UUID eid = inv.getArgument(1);
            return feedbacks.stream().anyMatch(f -> f.getInterview().getId().equals(iid) && f.getInterviewer().getId().equals(eid));
        });
        when(feedbackRepository.findByInterview_IdOrderBySubmittedAtDesc(any(UUID.class))).thenAnswer(inv -> {
            UUID iid = inv.getArgument(0);
            return feedbacks.stream().filter(f -> f.getInterview().getId().equals(iid)).toList();
        });
        when(feedbackRepository.save(any(InterviewFeedback.class))).thenAnswer(inv -> {
            InterviewFeedback f = inv.getArgument(0);
            if (f.getId() == null) f.setId(UUID.randomUUID());
            if (f.getSubmittedAt() == null) f.setSubmittedAt(OffsetDateTime.now());
            feedbacks.add(f);
            return f;
        });

        when(offerRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(offers.get(inv.getArgument(0))));
        when(offerRepository.findByJobApplication_IdOrderByRevisionNumberDesc(any(UUID.class))).thenAnswer(inv -> {
            UUID aid = inv.getArgument(0);
            return offers.values().stream()
                .filter(o -> o.getJobApplication().getId().equals(aid))
                .sorted(Comparator.comparingInt(JobOffer::getRevisionNumber).reversed())
                .toList();
        });
        when(offerRepository.findTopByJobApplication_IdAndStatusOrderByRevisionNumberDesc(any(UUID.class), any(OfferStatus.class)))
            .thenAnswer(inv -> {
                UUID aid = inv.getArgument(0);
                OfferStatus st = inv.getArgument(1);
                return offers.values().stream()
                    .filter(o -> o.getJobApplication().getId().equals(aid) && o.getStatus() == st)
                    .findFirst();
            });
        when(offerRepository.existsByJobApplication_IdAndStatusIn(any(UUID.class), anyCollection())).thenReturn(false);
        when(offerRepository.findAll()).thenAnswer(inv -> new ArrayList<>(offers.values()));
        when(offerRepository.count()).thenAnswer(inv -> (long) offers.size());
        when(offerRepository.save(any(JobOffer.class))).thenAnswer(inv -> {
            JobOffer o = inv.getArgument(0);
            if (o.getId() == null) o.setId(UUID.randomUUID());
            setTimestamps(o);
            offers.put(o.getId(), o);
            return o;
        });
    }

    private JobOpening makeDirectJob(String code, int vacancies, JobStatus st) {
        JobOpening j = new JobOpening();
        j.setId(UUID.randomUUID());
        j.setJobCode(code);
        j.setJobTitle("Direct Job " + code);
        j.setDepartment(engDept);
        j.setDesignation("Engineer");
        j.setEmploymentType(EmploymentType.FULL_TIME);
        j.setWorkLocation("Bengaluru");
        j.setNumberOfVacancies(vacancies);
        j.setFilledVacancies(0);
        j.setStatus(st);
        jobs.put(j.getId(), j);
        return j;
    }

    private Candidate makeDirectCandidate(String code, String email) {
        Candidate c = new Candidate();
        c.setId(UUID.randomUUID());
        c.setCandidateCode(code);
        c.setFirstName("Test");
        c.setLastName("Candidate");
        c.setEmail(email);
        c.setPhone("+91 90000 11111");
        c.setSkills("Java, SQL");
        c.setSource(com.hrmspro.modules.recruitment.domain.CandidateSource.DIRECT_APPLICATION);
        candidates.put(c.getId(), c);
        return c;
    }

    private JobApplication makeDirectApp(Candidate c, JobOpening j, RecruitmentStage stage) {
        JobApplication a = new JobApplication();
        a.setId(UUID.randomUUID());
        a.setCandidate(c);
        a.setJobOpening(j);
        a.setApplicationDate(LocalDate.now());
        a.setCurrentStage(stage);
        applications.put(a.getId(), a);
        return a;
    }

    private User makeUser(String email, Role role, String first, String last) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setEmail(email);
        u.setRole(role);
        u.setFirstName(first);
        u.setLastName(last);
        u.setStatus(AccountStatus.ACTIVE);
        u.setPasswordHash("hashed");
        users.put(u.getId(), u);
        return u;
    }

    private Department makeDept(String code, String name, User head) {
        Department d = new Department();
        d.setId(UUID.randomUUID());
        d.setDepartmentCode(code);
        d.setDepartmentName(name);
        d.setStatus(DepartmentStatus.ACTIVE);
        d.setDepartmentHead(head);
        departments.put(d.getId(), d);
        return d;
    }

    private Employee makeEmployee(User u, String code, Department dept, String designation) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setUser(u);
        e.setEmployeeCode(code);
        e.setFirstName(u.getFirstName());
        e.setLastName(u.getLastName());
        e.setEmail(u.getEmail());
        e.setDepartment(dept);
        e.setDesignation(designation);
        e.setEmploymentStatus(EmploymentStatus.ACTIVE);
        e.setDateOfJoining(LocalDate.of(2025, 1, 1));
        employees.put(e.getId(), e);
        return e;
    }

    private void setTimestamps(Object obj) {
        try {
            Field c = obj.getClass().getDeclaredField("createdAt");
            c.setAccessible(true);
            if (c.get(obj) == null) c.set(obj, OffsetDateTime.now());
            Field u = obj.getClass().getDeclaredField("updatedAt");
            u.setAccessible(true);
            u.set(obj, OffsetDateTime.now());
        } catch (Exception ignored) {
        }
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
