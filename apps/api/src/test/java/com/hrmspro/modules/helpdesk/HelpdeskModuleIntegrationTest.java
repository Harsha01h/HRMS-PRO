package com.hrmspro.modules.helpdesk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.attendance.config.AttendanceClockConfig;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.service.DocumentAccessService;
import com.hrmspro.modules.documents.service.DocumentStorageService;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.helpdesk.config.HelpdeskProperties;
import com.hrmspro.modules.helpdesk.controller.HelpdeskController;
import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.MessageVisibility;
import com.hrmspro.modules.helpdesk.domain.SLAPolicy;
import com.hrmspro.modules.helpdesk.domain.SupportGroup;
import com.hrmspro.modules.helpdesk.domain.TicketAttachment;
import com.hrmspro.modules.helpdesk.domain.TicketCategory;
import com.hrmspro.modules.helpdesk.domain.TicketEscalation;
import com.hrmspro.modules.helpdesk.domain.TicketFeedback;
import com.hrmspro.modules.helpdesk.domain.TicketHistory;
import com.hrmspro.modules.helpdesk.domain.TicketMessage;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketSequence;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.helpdesk.repository.SLAPolicyRepository;
import com.hrmspro.modules.helpdesk.repository.SupportGroupRepository;
import com.hrmspro.modules.helpdesk.repository.TicketAttachmentRepository;
import com.hrmspro.modules.helpdesk.repository.TicketCategoryRepository;
import com.hrmspro.modules.helpdesk.repository.TicketEscalationRepository;
import com.hrmspro.modules.helpdesk.repository.TicketFeedbackRepository;
import com.hrmspro.modules.helpdesk.repository.TicketHistoryRepository;
import com.hrmspro.modules.helpdesk.repository.TicketMessageRepository;
import com.hrmspro.modules.helpdesk.repository.TicketSequenceRepository;
import com.hrmspro.modules.helpdesk.service.HelpdeskAccessService;
import com.hrmspro.modules.helpdesk.service.HelpdeskConfigService;
import com.hrmspro.modules.helpdesk.service.HelpdeskEscalationSchedulerService;
import com.hrmspro.modules.helpdesk.service.HelpdeskMapper;
import com.hrmspro.modules.helpdesk.service.HelpdeskReportService;
import com.hrmspro.modules.helpdesk.service.HelpdeskSanitizerAndWorkflowValidator;
import com.hrmspro.modules.helpdesk.service.HelpdeskTicketService;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.repository.PayrollRecordRepository;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.HelpdeskLifecycleEvent;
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
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = HelpdeskController.class)
@ActiveProfiles("test")
@EnableConfigurationProperties({HelpdeskProperties.class, DocumentsProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    AttendanceClockConfig.class,
    DocumentStorageService.class,
    HelpdeskSanitizerAndWorkflowValidator.class,
    HelpdeskAccessService.class,
    HelpdeskMapper.class,
    HelpdeskConfigService.class,
    HelpdeskTicketService.class,
    HelpdeskEscalationSchedulerService.class,
    HelpdeskReportService.class,
    HelpdeskModuleIntegrationTest.EventCollector.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class HelpdeskModuleIntegrationTest {

    @TestConfiguration
    static class EventCollector {
        static final List<HelpdeskLifecycleEvent> EVENTS = new CopyOnWriteArrayList<>();

        @EventListener
        void onEvent(HelpdeskLifecycleEvent event) {
            EVENTS.add(event);
        }
    }

    @TempDir
    static Path tempStorageDir;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private DocumentsProperties documentsProperties;

    @MockBean private HelpdeskTicketRepository ticketRepository;
    @MockBean private TicketCategoryRepository categoryRepository;
    @MockBean private SupportGroupRepository groupRepository;
    @MockBean private SLAPolicyRepository slaPolicyRepository;
    @MockBean private TicketSequenceRepository sequenceRepository;
    @MockBean private TicketMessageRepository messageRepository;
    @MockBean private TicketAttachmentRepository attachmentRepository;
    @MockBean private TicketHistoryRepository historyRepository;
    @MockBean private TicketEscalationRepository escalationRepository;
    @MockBean private TicketFeedbackRepository feedbackRepository;

    @MockBean private DepartmentRepository departmentRepository;
    @MockBean private EmployeeRepository employeeRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private AttendanceRecordRepository attendanceRecordRepository;
    @MockBean private LeaveRequestRepository leaveRequestRepository;
    @MockBean private PayrollRecordRepository payrollRecordRepository;
    @MockBean private PayslipRepository payslipRepository;
    @MockBean private DocumentRepository documentRepository;
    @MockBean private DocumentAccessService documentAccessService;
    @MockBean private RefreshTokenRepository refreshTokenRepository;
    @MockBean private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final Map<UUID, Department> departments = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employees = new ConcurrentHashMap<>();
    private final Map<UUID, SLAPolicy> slaPolicies = new ConcurrentHashMap<>();
    private final Map<UUID, SupportGroup> groups = new ConcurrentHashMap<>();
    private final Map<UUID, TicketCategory> categories = new ConcurrentHashMap<>();
    private final Map<Integer, TicketSequence> sequences = new ConcurrentHashMap<>();
    private final Map<UUID, HelpdeskTicket> tickets = new ConcurrentHashMap<>();
    private final List<TicketMessage> messages = new CopyOnWriteArrayList<>();
    private final Map<UUID, TicketAttachment> attachments = new ConcurrentHashMap<>();
    private final List<TicketHistory> history = new CopyOnWriteArrayList<>();
    private final List<TicketEscalation> escalations = new CopyOnWriteArrayList<>();
    private final Map<UUID, TicketFeedback> feedbacks = new ConcurrentHashMap<>();
    private final Map<UUID, Payslip> payslips = new ConcurrentHashMap<>();
    private final Map<UUID, LeaveRequest> leaves = new ConcurrentHashMap<>();

    private User superAdmin;
    private User hrAdmin;
    private User managerUser;
    private User emp1User;
    private User emp2User;
    private User itAgentUser;

    private Employee emp1;
    private Employee emp2;
    private Employee itAgentEmp;
    private Employee terminatedEmp;

    private String superToken;
    private String hrToken;
    private String managerToken;
    private String emp1Token;
    private String emp2Token;
    private String itAgentToken;

    @BeforeEach
    void setUp() {
        EventCollector.EVENTS.clear();
        users.clear();
        departments.clear();
        employees.clear();
        slaPolicies.clear();
        groups.clear();
        categories.clear();
        sequences.clear();
        tickets.clear();
        messages.clear();
        attachments.clear();
        history.clear();
        escalations.clear();
        feedbacks.clear();
        payslips.clear();
        leaves.clear();

        documentsProperties.setStorageDir(tempStorageDir.toString());

        superAdmin = makeUser("admin@hrmspro.com", Role.SUPER_ADMIN, "Riya", "Admin", "Executive");
        hrAdmin = makeUser("hr@hrmspro.com", Role.HR_ADMIN, "Kabir", "Mehta", "People Operations");
        managerUser = makeUser("mgr@hrmspro.com", Role.SENIOR_MANAGER, "Ananya", "Rao", "Engineering");
        emp1User = makeUser("emp1@hrmspro.com", Role.EMPLOYEE, "Dev", "Khanna", "Engineering");
        emp2User = makeUser("emp2@hrmspro.com", Role.EMPLOYEE, "Neha", "Verma", "Finance");
        itAgentUser = makeUser("it@hrmspro.com", Role.EMPLOYEE, "Arjun", "IT", "IT Operations");
        User termUser = makeUser("term@hrmspro.com", Role.EMPLOYEE, "Former", "Staff", "Engineering");

        Department engDept = makeDept("ENG", "Engineering");
        Department itDept = makeDept("IT", "IT Operations");

        makeEmployee("EMP-0001", superAdmin, itDept, EmploymentStatus.ACTIVE);
        makeEmployee("EMP-0002", hrAdmin, engDept, EmploymentStatus.ACTIVE);
        makeEmployee("EMP-0003", managerUser, engDept, EmploymentStatus.ACTIVE);
        emp1 = makeEmployee("EMP-0004", emp1User, engDept, EmploymentStatus.ACTIVE);
        emp2 = makeEmployee("EMP-0005", emp2User, engDept, EmploymentStatus.ACTIVE);
        itAgentEmp = makeEmployee("EMP-0006", itAgentUser, itDept, EmploymentStatus.ACTIVE);
        terminatedEmp = makeEmployee("EMP-0007", termUser, engDept, EmploymentStatus.TERMINATED);

        superToken = jwtService.generateAccessToken(superAdmin);
        hrToken = jwtService.generateAccessToken(hrAdmin);
        managerToken = jwtService.generateAccessToken(managerUser);
        emp1Token = jwtService.generateAccessToken(emp1User);
        emp2Token = jwtService.generateAccessToken(emp2User);
        itAgentToken = jwtService.generateAccessToken(itAgentUser);

        wireRepositories();
    }

    @Test
    void fullHelpdeskEndToEndSecurityConfidentialitySlaAndReportsFlow() throws Exception {
        // 1. Auth & RBAC guards
        mockMvc.perform(get("/api/v1/helpdesk/tickets/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/helpdesk/categories")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Test","code":"TST","defaultPriority":"MEDIUM","confidentialityLevel":"STANDARD","active":true}
                    """))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/helpdesk/tickets")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());

        // 2. Super Admin creates SLA Policies, Support Groups & Categories
        MvcResult slaRes = mockMvc.perform(post("/api/v1/helpdesk/sla-policies")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Standard High","priority":"HIGH","firstResponseMinutes":60,"resolutionMinutes":480,"calendarType":"ELAPSED_24X7","pauseOnWaitingForEmployee":true,"escalationEnabled":true,"active":true}
                    """))
            .andExpect(status().isCreated())
            .andReturn();
        String highSlaId = readId(slaRes);

        // Terminated member in support group must be rejected
        mockMvc.perform(post("/api/v1/helpdesk/groups")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"IT Desk","code":"IT_SUPPORT","memberEmployeeIds":["%s"],"active":true}
                    """.formatted(terminatedEmp.getId())))
            .andExpect(status().isBadRequest());

        MvcResult groupRes = mockMvc.perform(post("/api/v1/helpdesk/groups")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"IT Desk","code":"IT_SUPPORT","groupLeadEmployeeId":"%s","memberEmployeeIds":["%s"],"active":true}
                    """.formatted(itAgentEmp.getId(), itAgentEmp.getId())))
            .andExpect(status().isCreated())
            .andReturn();
        String itGroupId = readId(groupRes);

        MvcResult itCatRes = mockMvc.perform(post("/api/v1/helpdesk/categories")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"IT & Access","code":"IT_ACCESS","defaultPriority":"HIGH","defaultSupportGroupId":"%s","slaPolicyId":"%s","confidentialityLevel":"STANDARD","active":true}
                    """.formatted(itGroupId, highSlaId)))
            .andExpect(status().isCreated())
            .andReturn();
        String itCatId = readId(itCatRes);

        MvcResult payCatRes = mockMvc.perform(post("/api/v1/helpdesk/categories")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Payroll Query","code":"PAYROLL_DISCREPANCY","defaultPriority":"HIGH","slaPolicyId":"%s","confidentialityLevel":"CONFIDENTIAL_PAYROLL","active":true}
                    """.formatted(highSlaId)))
            .andExpect(status().isCreated())
            .andReturn();
        String payCatId = readId(payCatRes);

        // Prepare related payslips for ownership test
        Payslip emp1Payslip = makePayslip(emp1, "PS-2026-04-001");
        Payslip emp2Payslip = makePayslip(emp2, "PS-2026-04-002");

        // Cross-employee payslip link must be rejected
        mockMvc.perform(post("/api/v1/helpdesk/tickets")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"categoryId":"%s","subject":"=1+1 Payslip mismatch","description":"Net pay differs from attendance","relatedEntityType":"PAYSLIP","relatedEntityId":"%s"}
                    """.formatted(payCatId, emp2Payslip.getId())))
            .andExpect(status().isForbidden());

        // 3. Employee1 creates IT ticket linked to own leave request + verifies unique sequential number & duplicate guard
        LeaveRequest emp1Leave = makeLeave(emp1);
        MvcResult ticket1Res = mockMvc.perform(post("/api/v1/helpdesk/tickets")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"categoryId":"%s","subject":"VPN disconnects on MacBook","description":"Drops every 15 minutes during sprint call","relatedEntityType":"LEAVE_REQUEST","relatedEntityId":"%s"}
                    """.formatted(itCatId, emp1Leave.getId())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.ticketNumber").value(containsString("HD-")))
            .andExpect(jsonPath("$.status").value("OPEN"))
            .andReturn();
        String ticket1Id = readId(ticket1Res);

        // Duplicate identical submission inside window rejected with 409
        mockMvc.perform(post("/api/v1/helpdesk/tickets")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"categoryId":"%s","subject":"VPN disconnects on MacBook","description":"Drops every 15 minutes during sprint call"}
                    """.formatted(itCatId)))
            .andExpect(status().isConflict());

        // 4. Confidential Payroll ticket created with emp1's own payslip
        MvcResult payTicketRes = mockMvc.perform(post("/api/v1/helpdesk/tickets")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"categoryId":"%s","subject":"=cmd|' /C calc'!A0 tax mismatch","description":"TDS deduction looks doubled on April payslip","relatedEntityType":"PAYSLIP","relatedEntityId":"%s"}
                    """.formatted(payCatId, emp1Payslip.getId())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.confidentialityLevel").value("CONFIDENTIAL_PAYROLL"))
            .andReturn();
        String payTicketId = readId(payTicketRes);

        // IT support agent & Senior Manager MUST be blocked from accessing confidential payroll ticket!
        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + payTicketId)
                .header("Authorization", "Bearer " + itAgentToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + payTicketId)
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());

        // HR Admin CAN access confidential payroll ticket
        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + payTicketId)
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.relatedNavigationPath").value("/payroll"));

        // 5. Cross-employee view & support assignment + internal note privacy + SLA pause
        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + ticket1Id)
                .header("Authorization", "Bearer " + emp2Token))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/assign")
                .header("Authorization", "Bearer " + itAgentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"assigneeEmployeeId":"%s","supportGroupId":"%s","reason":"Triaged to Arjun"}
                    """.formatted(itAgentEmp.getId(), itGroupId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ASSIGNED"));

        // Non-support requester forbidden from posting internal note
        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/internal-notes")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"message":"Trying private note"}
                    """))
            .andExpect(status().isForbidden());

        // Support posts private internal note -> MUST NOT set firstRespondedAt and MUST BE HIDDEN from requester
        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/internal-notes")
                .header("Authorization", "Bearer " + itAgentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"message":"SECRET_INTERNAL_TRIAGE_NOTE check radius logs"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.visibility").value("SUPPORT_ONLY"));

        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + ticket1Id)
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ticket.firstRespondedAt").isEmpty());

        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + ticket1Id + "/messages")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items[*].message", not(hasItem(containsString("SECRET_INTERNAL_TRIAGE_NOTE")))));

        // Support sends public reply requesting more info -> sets firstRespondedAt & enters WAITING_FOR_EMPLOYEE
        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/messages")
                .header("Authorization", "Bearer " + itAgentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"message":"Please share your VPN client version.","requestAdditionalInfo":true}
                    """))
            .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + ticket1Id)
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ticket.status").value("WAITING_FOR_EMPLOYEE"))
            .andExpect(jsonPath("$.ticket.slaPaused").value(true))
            .andExpect(jsonPath("$.ticket.firstRespondedAt").isNotEmpty());

        // 6. Attachments: invalid rejected, valid PDF stored & authenticated download headers verified, cross-employee 403
        MockMultipartFile exe = new MockMultipartFile("file", "bad.exe", "application/octet-stream", "MZ".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/helpdesk/tickets/" + ticket1Id + "/attachments").file(exe)
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isBadRequest());

        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile pdf = new MockMultipartFile("file", "vpn-logs.pdf", "application/pdf", pdfBytes);
        MvcResult attRes = mockMvc.perform(multipart("/api/v1/helpdesk/tickets/" + ticket1Id + "/attachments").file(pdf)
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isCreated())
            .andReturn();
        String attId = readId(attRes);

        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + ticket1Id + "/attachments/" + attId + "/download")
                .header("Authorization", "Bearer " + emp2Token))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/helpdesk/tickets/" + ticket1Id + "/attachments/" + attId + "/download")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andExpect(header().string("Content-Security-Policy", containsString("sandbox")))
            .andExpect(header().string("Content-Disposition", containsString("vpn-logs.pdf")));

        // 7. Escalation scheduler breach detection & idempotency
        HelpdeskTicket payTicket = tickets.get(UUID.fromString(payTicketId));
        payTicket.setFirstResponseDueAt(OffsetDateTime.now().minusHours(3));
        payTicket.setResolutionDueAt(OffsetDateTime.now().minusHours(1));

        mockMvc.perform(post("/api/v1/helpdesk/escalations/run")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.slaBreachesDetected").value(2))
            .andExpect(jsonPath("$.escalationsTriggered").value(2));

        mockMvc.perform(post("/api/v1/helpdesk/escalations/run")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.slaBreachesDetected").value(0))
            .andExpect(jsonPath("$.escalationsTriggered").value(0));

        // 8. Resolve, Reopen, Re-resolve, Feedback, Duplicate Feedback 409, Close
        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/resolve")
                .header("Authorization", "Bearer " + itAgentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"resolutionSummary":"Upgraded OpenVPN profile and cleared DNS cache."}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/reopen")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"reason":"Disconnected again after sleep mode."}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REOPENED"))
            .andExpect(jsonPath("$.reopenCount").value(1));

        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/resolve")
                .header("Authorization", "Bearer " + itAgentToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"resolutionSummary":"Applied keep-alive interval fix permanently."}
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/feedback")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"rating":5,"comments":"Quick and thorough fix!"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.rating").value(5));

        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/feedback")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"rating":4,"comments":"Duplicate"}
                    """))
            .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/helpdesk/tickets/" + ticket1Id + "/close")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CLOSED"));

        // 9. Reports & Formula-Safe CSV Export
        mockMvc.perform(get("/api/v1/helpdesk/reports/sla")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalTickets").value(2))
            .andExpect(jsonPath("$.reopenedCount").value(1));

        MvcResult csvRes = mockMvc.perform(get("/api/v1/helpdesk/reports/export-csv")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("text/csv"))
            .andReturn();
        String csv = csvRes.getResponse().getContentAsString();
        assertThat(csv).contains("HD-2026-000001", "HD-2026-000002");
        assertThat(csv).doesNotContain("=cmd|");

        // Non-HR IT support agent report/export excludes CONFIDENTIAL_PAYROLL tickets
        MvcResult itCsvRes = mockMvc.perform(get("/api/v1/helpdesk/reports/export-csv")
                .header("Authorization", "Bearer " + itAgentToken))
            .andExpect(status().isOk())
            .andReturn();
        String itCsv = itCsvRes.getResponse().getContentAsString();
        assertThat(itCsv).contains("HD-2026-000001");
        assertThat(itCsv).doesNotContain("HD-2026-000002");

        assertThat(EventCollector.EVENTS).isNotEmpty();
    }

    private void wireRepositories() {
        when(userRepository.findByEmailIgnoreCase(anyString()))
            .thenAnswer(inv -> users.values().stream()
                .filter(u -> u.getEmail().equalsIgnoreCase(inv.getArgument(0)))
                .findFirst());
        when(userRepository.findById(any()))
            .thenAnswer(inv -> Optional.ofNullable(users.get(inv.getArgument(0))));
        when(userRepository.findByRoleInAndStatus(anyCollection(), any(AccountStatus.class)))
            .thenAnswer(inv -> {
                Collection<Role> roles = inv.getArgument(0);
                AccountStatus status = inv.getArgument(1);
                return users.values().stream()
                    .filter(u -> roles.contains(u.getRole()) && u.getStatus() == status)
                    .toList();
            });

        when(departmentRepository.findById(any()))
            .thenAnswer(inv -> Optional.ofNullable(departments.get(inv.getArgument(0))));
        when(employeeRepository.findWithDetailsByUser_Id(any()))
            .thenAnswer(inv -> employees.values().stream()
                .filter(e -> e.getUser() != null && e.getUser().getId().equals(inv.getArgument(0)))
                .findFirst());
        when(employeeRepository.findWithDetailsById(any()))
            .thenAnswer(inv -> Optional.ofNullable(employees.get(inv.getArgument(0))));

        when(slaPolicyRepository.save(any())).thenAnswer(inv -> {
            SLAPolicy s = inv.getArgument(0);
            if (s.getId() == null) s.setId(UUID.randomUUID());
            setTimestampsIfMissing(s);
            slaPolicies.put(s.getId(), s);
            return s;
        });
        when(slaPolicyRepository.findById(any())).thenAnswer(inv -> Optional.ofNullable(slaPolicies.get(inv.getArgument(0))));
        when(slaPolicyRepository.findAllByOrderByPriorityAscNameAsc())
            .thenAnswer(inv -> slaPolicies.values().stream().toList());
        when(slaPolicyRepository.findFirstByPriorityAndActiveTrueOrderByCreatedAtAsc(any()))
            .thenAnswer(inv -> slaPolicies.values().stream()
                .filter(s -> s.isActive() && s.getPriority() == inv.getArgument(0))
                .findFirst());
        when(slaPolicyRepository.existsByNameIgnoreCase(anyString()))
            .thenAnswer(inv -> slaPolicies.values().stream().anyMatch(s -> s.getName().equalsIgnoreCase(inv.getArgument(0))));

        when(groupRepository.save(any())).thenAnswer(inv -> {
            SupportGroup g = inv.getArgument(0);
            if (g.getId() == null) g.setId(UUID.randomUUID());
            setTimestampsIfMissing(g);
            groups.put(g.getId(), g);
            return g;
        });
        when(groupRepository.findWithDetailsById(any())).thenAnswer(inv -> Optional.ofNullable(groups.get(inv.getArgument(0))));
        when(groupRepository.findAllByOrderByNameAsc()).thenAnswer(inv -> groups.values().stream().toList());
        when(groupRepository.findActiveGroupsForEmployee(any())).thenAnswer(inv -> {
            UUID empId = inv.getArgument(0);
            return groups.values().stream()
                .filter(SupportGroup::isActive)
                .filter(g -> (g.getGroupLead() != null && g.getGroupLead().getId().equals(empId))
                    || g.getMembers().stream().anyMatch(m -> m.getId().equals(empId)))
                .toList();
        });
        when(groupRepository.existsByCodeIgnoreCase(anyString()))
            .thenAnswer(inv -> groups.values().stream().anyMatch(g -> g.getCode().equalsIgnoreCase(inv.getArgument(0))));
        when(groupRepository.existsByNameIgnoreCase(anyString()))
            .thenAnswer(inv -> groups.values().stream().anyMatch(g -> g.getName().equalsIgnoreCase(inv.getArgument(0))));

        when(categoryRepository.save(any())).thenAnswer(inv -> {
            TicketCategory c = inv.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            setTimestampsIfMissing(c);
            categories.put(c.getId(), c);
            return c;
        });
        when(categoryRepository.findWithDetailsById(any())).thenAnswer(inv -> Optional.ofNullable(categories.get(inv.getArgument(0))));
        when(categoryRepository.findAllByOrderByNameAsc()).thenAnswer(inv -> categories.values().stream().toList());
        when(categoryRepository.findByActiveTrueOrderByNameAsc())
            .thenAnswer(inv -> categories.values().stream().filter(TicketCategory::isActive).toList());
        when(categoryRepository.existsByCodeIgnoreCase(anyString()))
            .thenAnswer(inv -> categories.values().stream().anyMatch(c -> c.getCode().equalsIgnoreCase(inv.getArgument(0))));

        when(sequenceRepository.findLockedByYear(anyInt()))
            .thenAnswer(inv -> Optional.ofNullable(sequences.get(inv.getArgument(0))));
        when(sequenceRepository.save(any())).thenAnswer(inv -> {
            TicketSequence s = inv.getArgument(0);
            sequences.put(s.getSeqYear(), s);
            return s;
        });

        when(ticketRepository.save(any())).thenAnswer(inv -> {
            HelpdeskTicket t = inv.getArgument(0);
            if (t.getId() == null) t.setId(UUID.randomUUID());
            setTimestampsIfMissing(t);
            tickets.put(t.getId(), t);
            return t;
        });
        when(ticketRepository.findWithDetailsById(any())).thenAnswer(inv -> Optional.ofNullable(tickets.get(inv.getArgument(0))));
        when(ticketRepository.findLockedById(any())).thenAnswer(inv -> Optional.ofNullable(tickets.get(inv.getArgument(0))));
        when(ticketRepository.findAll()).thenAnswer(inv -> tickets.values().stream().toList());
        when(ticketRepository.findAll(any(Specification.class), any(Pageable.class)))
            .thenAnswer(inv -> {
                Pageable p = inv.getArgument(1);
                List<HelpdeskTicket> list = tickets.values().stream()
                    .sorted(Comparator.comparing(HelpdeskTicket::getCreatedAt).reversed())
                    .toList();
                return new PageImpl<>(list, p, list.size());
            });
        when(ticketRepository.findByStatusIn(anyCollection()))
            .thenAnswer(inv -> {
                Collection<TicketStatus> statuses = inv.getArgument(0);
                return tickets.values().stream().filter(t -> statuses.contains(t.getStatus())).toList();
            });
        when(ticketRepository.existsByTicketNumberIgnoreCase(anyString()))
            .thenAnswer(inv -> tickets.values().stream().anyMatch(t -> t.getTicketNumber().equalsIgnoreCase(inv.getArgument(0))));
        when(ticketRepository.existsByRequester_IdAndCategory_IdAndSubjectIgnoreCaseAndCreatedAtGreaterThanEqual(
            any(), any(), anyString(), any()))
            .thenAnswer(inv -> {
                UUID reqId = inv.getArgument(0);
                UUID catId = inv.getArgument(1);
                String subj = inv.getArgument(2);
                OffsetDateTime since = inv.getArgument(3);
                return tickets.values().stream().anyMatch(t ->
                    t.getRequester().getId().equals(reqId)
                        && t.getCategory().getId().equals(catId)
                        && t.getSubject().equalsIgnoreCase(subj)
                        && !t.getCreatedAt().isBefore(since));
            });

        when(messageRepository.save(any())).thenAnswer(inv -> {
            TicketMessage m = inv.getArgument(0);
            if (m.getId() == null) m.setId(UUID.randomUUID());
            setTimestampsIfMissing(m);
            messages.add(m);
            return m;
        });
        when(messageRepository.findByTicket_IdAndVisibilityInOrderByCreatedAtAsc(any(), anyCollection(), any(Pageable.class)))
            .thenAnswer(inv -> {
                UUID tid = inv.getArgument(0);
                Collection<MessageVisibility> vis = inv.getArgument(1);
                Pageable p = inv.getArgument(2);
                List<TicketMessage> list = messages.stream()
                    .filter(m -> m.getTicket().getId().equals(tid) && vis.contains(m.getVisibility()))
                    .sorted(Comparator.comparing(TicketMessage::getCreatedAt))
                    .toList();
                return new PageImpl<>(list, p, list.size());
            });

        when(attachmentRepository.save(any())).thenAnswer(inv -> {
            TicketAttachment a = inv.getArgument(0);
            if (a.getId() == null) a.setId(UUID.randomUUID());
            setTimestampsIfMissing(a);
            attachments.put(a.getId(), a);
            return a;
        });
        when(attachmentRepository.findByTicket_IdOrderByCreatedAtAsc(any()))
            .thenAnswer(inv -> attachments.values().stream()
                .filter(a -> a.getTicket().getId().equals(inv.getArgument(0)))
                .toList());
        when(attachmentRepository.findWithDetailsByIdAndTicket_Id(any(), any()))
            .thenAnswer(inv -> Optional.ofNullable(attachments.get(inv.getArgument(0)))
                .filter(a -> a.getTicket().getId().equals(inv.getArgument(1))));

        when(historyRepository.save(any())).thenAnswer(inv -> {
            TicketHistory h = inv.getArgument(0);
            if (h.getId() == null) h.setId(UUID.randomUUID());
            history.add(h);
            return h;
        });
        when(historyRepository.findByTicket_IdOrderByPerformedAtDesc(any()))
            .thenAnswer(inv -> history.stream().filter(h -> h.getTicket().getId().equals(inv.getArgument(0))).toList());

        when(escalationRepository.save(any())).thenAnswer(inv -> {
            TicketEscalation e = inv.getArgument(0);
            if (e.getId() == null) e.setId(UUID.randomUUID());
            escalations.add(e);
            return e;
        });
        when(escalationRepository.saveAndFlush(any())).thenAnswer(inv -> {
            TicketEscalation e = inv.getArgument(0);
            if (e.getId() == null) e.setId(UUID.randomUUID());
            escalations.add(e);
            return e;
        });
        when(escalationRepository.existsByTicket_IdAndEscalationKindAndEscalationLevel(any(), anyString(), anyInt()))
            .thenAnswer(inv -> escalations.stream().anyMatch(e ->
                e.getTicket().getId().equals(inv.getArgument(0))
                    && e.getEscalationKind().equals(inv.getArgument(1))
                    && e.getEscalationLevel() == (int) inv.getArgument(2)));
        when(escalationRepository.findByTicket_IdOrderByEscalatedAtDesc(any()))
            .thenAnswer(inv -> escalations.stream().filter(e -> e.getTicket().getId().equals(inv.getArgument(0))).toList());

        when(feedbackRepository.existsByTicket_Id(any()))
            .thenAnswer(inv -> feedbacks.values().stream().anyMatch(f -> f.getTicket().getId().equals(inv.getArgument(0))));
        when(feedbackRepository.save(any())).thenAnswer(inv -> {
            TicketFeedback f = inv.getArgument(0);
            if (f.getId() == null) f.setId(UUID.randomUUID());
            feedbacks.put(f.getId(), f);
            return f;
        });
        when(feedbackRepository.findWithDetailsByTicket_Id(any()))
            .thenAnswer(inv -> feedbacks.values().stream().filter(f -> f.getTicket().getId().equals(inv.getArgument(0))).findFirst());
        when(feedbackRepository.findAllByOrderBySubmittedAtDesc())
            .thenAnswer(inv -> feedbacks.values().stream().toList());

        when(payslipRepository.findWithDetailsById(any()))
            .thenAnswer(inv -> Optional.ofNullable(payslips.get(inv.getArgument(0))));
        when(leaveRequestRepository.findWithDetailsById(any()))
            .thenAnswer(inv -> Optional.ofNullable(leaves.get(inv.getArgument(0))));
        when(leaveRequestRepository.findById(any()))
            .thenAnswer(inv -> Optional.ofNullable(leaves.get(inv.getArgument(0))));
    }

    private User makeUser(String email, Role role, String first, String last, String deptName) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setEmail(email);
        u.setPasswordHash("hashed");
        u.setFirstName(first);
        u.setLastName(last);
        u.setPhone("9999999999");
        u.setDesignation("Specialist");
        u.setEmployeeId("EMP-" + email.hashCode());
        u.setRole(role);
        u.setStatus(AccountStatus.ACTIVE);
        u.setDepartment(deptName);
        users.put(u.getId(), u);
        return u;
    }

    private Department makeDept(String code, String name) {
        Department d = new Department();
        d.setId(UUID.randomUUID());
        d.setDepartmentCode(code);
        d.setDepartmentName(name);
        d.setStatus(DepartmentStatus.ACTIVE);
        departments.put(d.getId(), d);
        return d;
    }

    private Employee makeEmployee(String code, User user, Department dept, EmploymentStatus status) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode(code);
        e.setUser(user);
        e.setFirstName(user.getFirstName());
        e.setLastName(user.getLastName());
        e.setEmail(user.getEmail());
        e.setDepartment(dept);
        e.setEmploymentStatus(status);
        employees.put(e.getId(), e);
        return e;
    }

    private Payslip makePayslip(Employee emp, String number) {
        Payslip p = new Payslip();
        p.setId(UUID.randomUUID());
        p.setEmployee(emp);
        p.setPayslipNumber(number);
        p.setPayrollMonth(4);
        p.setPayrollYear(2026);
        p.setStatus(PayslipStatus.PUBLISHED);
        payslips.put(p.getId(), p);
        return p;
    }

    private LeaveRequest makeLeave(Employee emp) {
        LeaveType lt = new LeaveType();
        lt.setName("Annual Leave");
        LeaveRequest lr = new LeaveRequest();
        lr.setId(UUID.randomUUID());
        lr.setEmployee(emp);
        lr.setLeaveType(lt);
        lr.setStartDate(LocalDate.of(2026, 5, 10));
        lr.setEndDate(LocalDate.of(2026, 5, 11));
        lr.setStatus(LeaveStatus.APPROVED);
        leaves.put(lr.getId(), lr);
        return lr;
    }

    private String readId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asText();
    }

    private static void setTimestampsIfMissing(Object entity) {
        Class<?> cls = entity.getClass();
        while (cls != null) {
            for (Field f : cls.getDeclaredFields()) {
                if ((f.getName().equals("createdAt") || f.getName().equals("updatedAt"))
                    && f.getType().equals(OffsetDateTime.class)) {
                    try {
                        f.setAccessible(true);
                        if (f.get(entity) == null) {
                            f.set(entity, OffsetDateTime.now());
                        }
                    } catch (IllegalAccessException ignored) {
                    }
                }
            }
            cls = cls.getSuperclass();
        }
    }
}
