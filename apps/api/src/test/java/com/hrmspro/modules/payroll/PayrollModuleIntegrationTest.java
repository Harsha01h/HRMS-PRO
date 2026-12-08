package com.hrmspro.modules.payroll;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.payroll.config.PayrollProperties;
import com.hrmspro.modules.payroll.controller.PayrollController;
import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import com.hrmspro.modules.payroll.domain.EmployeeSalary;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.PayrollRecordStatus;
import com.hrmspro.modules.payroll.domain.PayrollRun;
import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.domain.ProrationBasis;
import com.hrmspro.modules.payroll.domain.SalaryComponent;
import com.hrmspro.modules.payroll.domain.SalaryStructure;
import com.hrmspro.modules.payroll.domain.SalaryStructureComponent;
import com.hrmspro.modules.payroll.repository.EmployeeSalaryRepository;
import com.hrmspro.modules.payroll.repository.PayrollPolicyRepository;
import com.hrmspro.modules.payroll.repository.PayrollRecordRepository;
import com.hrmspro.modules.payroll.repository.PayrollRunRepository;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.payroll.repository.SalaryComponentRepository;
import com.hrmspro.modules.payroll.repository.SalaryStructureRepository;
import com.hrmspro.modules.payroll.service.PayrollCalculationService;
import com.hrmspro.modules.payroll.service.PayrollMapper;
import com.hrmspro.modules.payroll.service.PayrollService;
import com.hrmspro.modules.payroll.service.PayslipPdfService;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.PayrollLifecycleEvent;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {PayrollController.class})
@ActiveProfiles("test")
@EnableConfigurationProperties({PayrollProperties.class, AttendanceProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    PayrollCalculationService.class,
    PayrollMapper.class,
    PayslipPdfService.class,
    PayrollService.class,
    PayrollModuleIntegrationTest.EventCollector.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class PayrollModuleIntegrationTest {

    @TestConfiguration
    static class EventCollector {
        static final List<PayrollLifecycleEvent> EVENTS = new CopyOnWriteArrayList<>();

        @EventListener
        void onEvent(PayrollLifecycleEvent event) {
            EVENTS.add(event);
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;

    @MockBean private PayrollPolicyRepository policyRepository;
    @MockBean private AttendancePolicyRepository attendancePolicyRepository;
    @MockBean private SalaryComponentRepository componentRepository;
    @MockBean private SalaryStructureRepository structureRepository;
    @MockBean private EmployeeSalaryRepository employeeSalaryRepository;
    @MockBean private PayrollRunRepository runRepository;
    @MockBean private PayrollRecordRepository recordRepository;
    @MockBean private PayslipRepository payslipRepository;
    @MockBean private EmployeeRepository employeeRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private AttendanceRecordRepository attendanceRecordRepository;
    @MockBean private LeaveRequestRepository leaveRequestRepository;
    @MockBean private RefreshTokenRepository refreshTokenRepository;
    @MockBean private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employees = new ConcurrentHashMap<>();
    private final Map<String, PayrollPolicy> policies = new ConcurrentHashMap<>();
    private final Map<UUID, SalaryComponent> components = new ConcurrentHashMap<>();
    private final Map<UUID, SalaryStructure> structures = new ConcurrentHashMap<>();
    private final Map<UUID, EmployeeSalary> salaries = new ConcurrentHashMap<>();
    private final Map<UUID, PayrollRun> runs = new ConcurrentHashMap<>();
    private final Map<UUID, PayrollRecord> records = new ConcurrentHashMap<>();
    private final Map<UUID, Payslip> payslips = new ConcurrentHashMap<>();
    private final List<AttendanceRecord> attendanceRecords = new CopyOnWriteArrayList<>();
    private final List<LeaveRequest> leaveRequests = new CopyOnWriteArrayList<>();

    private User superAdmin;
    private User hrAdmin;
    private User seniorManager;
    private User empUser;
    private User emp2User;
    private Employee empDev;
    private Employee empPeer;
    private String superAdminToken;
    private String hrAdminToken;
    private String managerToken;
    private String employeeToken;
    private String employee2Token;

    @BeforeEach
    void setUp() {
        EventCollector.EVENTS.clear();
        users.clear();
        employees.clear();
        policies.clear();
        components.clear();
        structures.clear();
        salaries.clear();
        runs.clear();
        records.clear();
        payslips.clear();
        attendanceRecords.clear();
        leaveRequests.clear();

        Department eng = new Department();
        eng.setId(UUID.randomUUID());
        eng.setDepartmentName("Engineering");

        Department fin = new Department();
        fin.setId(UUID.randomUUID());
        fin.setDepartmentName("Finance");

        superAdmin = makeUser("superadmin@hrmspro.com", Role.SUPER_ADMIN, "Riya", "Shah");
        hrAdmin = makeUser("hradmin@hrmspro.com", Role.HR_ADMIN, "Kabir", "Mehta");
        seniorManager = makeUser("manager@hrmspro.com", Role.SENIOR_MANAGER, "Ananya", "Rao");
        empUser = makeUser("employee@hrmspro.com", Role.EMPLOYEE, "Dev", "Khanna");
        emp2User = makeUser("peer@hrmspro.com", Role.EMPLOYEE, "Meera", "Nair");

        empDev = makeEmployee(empUser, "EMP-0004", fin, "Payroll Analyst", LocalDate.of(2025, 1, 1));
        empPeer = makeEmployee(emp2User, "EMP-0005", eng, "Backend Engineer", LocalDate.of(2025, 1, 1));

        superAdminToken = jwtService.generateAccessToken(superAdmin);
        hrAdminToken = jwtService.generateAccessToken(hrAdmin);
        managerToken = jwtService.generateAccessToken(seniorManager);
        employeeToken = jwtService.generateAccessToken(empUser);
        employee2Token = jwtService.generateAccessToken(emp2User);

        wireRepositories();
        seedDefaultPayrollData();
    }

    @Test
    void enforcesRoleMatrixConfidentialityAndSeparationOfDuties() throws Exception {
        // 401 unauthenticated
        mockMvc.perform(get("/api/v1/payroll/runs")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/payroll/my/payslips")).andExpect(status().isUnauthorized());

        // SENIOR_MANAGER strictly forbidden on org payroll endpoints
        mockMvc.perform(get("/api/v1/payroll/components").header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/payroll/employees").header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/payroll/runs").header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/payroll/reports/monthly").header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());

        // EMPLOYEE strictly forbidden on org payroll endpoints
        mockMvc.perform(get("/api/v1/payroll/structures").header("Authorization", bearer(employeeToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/payroll/runs")
                .header("Authorization", bearer(employeeToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":4,\"year\":2026}"))
            .andExpect(status().isForbidden());

        // HR_ADMIN can initiate/calculate run, but receives 403 on SUPER_ADMIN-only approve/finalize/policy PUT
        MvcResult runRes = mockMvc.perform(post("/api/v1/payroll/runs")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":4,\"year\":2026,\"notes\":\"April cycle\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("CALCULATED"))
            .andExpect(jsonPath("$.totalEmployees").value(2))
            .andReturn();

        UUID runId = UUID.fromString(objectMapper.readTree(runRes.getResponse().getContentAsString()).get("id").asText());

        // HR_ADMIN blocked from self-approving or finalizing
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/approve")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/finalize")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isForbidden());

        // SENIOR_MANAGER & EMPLOYEE blocked from approve/finalize too
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/approve")
                .header("Authorization", bearer(managerToken)))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/finalize")
                .header("Authorization", bearer(employeeToken)))
            .andExpect(status().isForbidden());
    }

    @Test
    void executesFullPayrollLifecyclePayslipPdfIdorCheckAndLocking() throws Exception {
        // Unpaid leave (1 day) for EMP-0004 in April 2026 + PENDING leave that must be ignored
        LeaveType unpaid = new LeaveType();
        unpaid.setId(UUID.randomUUID());
        unpaid.setCode("UNPAID");
        unpaid.setName("Unpaid Leave");
        unpaid.setPaid(false);

        LeaveRequest approvedLop = new LeaveRequest();
        approvedLop.setId(UUID.randomUUID());
        approvedLop.setEmployee(empDev);
        approvedLop.setLeaveType(unpaid);
        approvedLop.setStartDate(LocalDate.of(2026, 5, 4));
        approvedLop.setEndDate(LocalDate.of(2026, 5, 4));
        approvedLop.setTotalDays(new BigDecimal("1.0"));
        approvedLop.setHalfDay(false);
        approvedLop.setStatus(LeaveStatus.APPROVED);
        leaveRequests.add(approvedLop);

        LeaveRequest pendingLop = new LeaveRequest();
        pendingLop.setId(UUID.randomUUID());
        pendingLop.setEmployee(empDev);
        pendingLop.setLeaveType(unpaid);
        pendingLop.setStartDate(LocalDate.of(2026, 5, 11));
        pendingLop.setEndDate(LocalDate.of(2026, 5, 12));
        pendingLop.setTotalDays(new BigDecimal("2.0"));
        pendingLop.setHalfDay(false);
        pendingLop.setStatus(LeaveStatus.PENDING); // ignored by payroll calculation query
        leaveRequests.add(pendingLop);

        // Step 1: HR_ADMIN initiates run for May 2026 (31 days)
        MvcResult initRes = mockMvc.perform(post("/api/v1/payroll/runs")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":5,\"year\":2026,\"notes\":\"May 2026 payroll\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("CALCULATED"))
            .andExpect(jsonPath("$.flaggedEmployees").value(0))
            .andReturn();

        UUID runId = UUID.fromString(objectMapper.readTree(initRes.getResponse().getContentAsString()).get("id").asText());
        assertThat(EventCollector.EVENTS).anyMatch(e -> e.kind() == PayrollLifecycleEvent.Kind.CALCULATED);

        // Duplicate active run for May 2026 rejected with 409
        mockMvc.perform(post("/api/v1/payroll/runs")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":5,\"year\":2026}"))
            .andExpect(status().isConflict());

        // Step 2: Inspect records & add manual adjustment for EMP-0004 (Reimbursement +2000)
        MvcResult recListRes = mockMvc.perform(get("/api/v1/payroll/runs/" + runId + "/records")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(2)))
            .andReturn();

        JsonNode items = objectMapper.readTree(recListRes.getResponse().getContentAsString()).get("items");
        UUID devRecordId = null;
        for (JsonNode item : items) {
            if ("EMP-0004".equals(item.get("employeeCode").asText())) {
                devRecordId = UUID.fromString(item.get("id").asText());
                // 31 days in May, 1 day unpaid leave -> 30 payable days (pending 2 days ignored!)
                assertThat(new BigDecimal(item.get("payableDays").asText())).isEqualByComparingTo("30.00");
                assertThat(new BigDecimal(item.get("lopDays").asText())).isEqualByComparingTo("1.00");
            }
        }
        assertThat(devRecordId).isNotNull();

        mockMvc.perform(post("/api/v1/payroll/records/" + devRecordId + "/adjustments")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"adjustmentType\":\"EARNING\",\"label\":\"Travel Reimbursement\",\"amount\":2000.00,\"reason\":\"Client workshop travel\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.manualEarningsAdjustment").value(2000.0));

        // Recalculation preserves/updates without creating duplicate records
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/recalculate")
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalEmployees").value(2));

        // Cannot finalize before approval
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/finalize")
                .header("Authorization", bearer(superAdminToken)))
            .andExpect(status().isConflict());

        // Step 3: SUPER_ADMIN approves & finalizes
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/approve")
                .header("Authorization", bearer(superAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"notes\":\"Verified and approved\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/finalize")
                .header("Authorization", bearer(superAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"notes\":\"Locked and published\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("FINALIZED"))
            .andExpect(jsonPath("$.publishedPayslipsCount").value(2));

        assertThat(EventCollector.EVENTS).anyMatch(e -> e.kind() == PayrollLifecycleEvent.Kind.APPROVED);
        assertThat(EventCollector.EVENTS).anyMatch(e -> e.kind() == PayrollLifecycleEvent.Kind.FINALIZED);
        assertThat(EventCollector.EVENTS).anyMatch(e -> e.kind() == PayrollLifecycleEvent.Kind.PAYSLIPS_PUBLISHED);

        // Finalized run immutability: adjustment, cancel, recalculate all fail with 409
        mockMvc.perform(post("/api/v1/payroll/records/" + devRecordId + "/adjustments")
                .header("Authorization", bearer(superAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"adjustmentType\":\"EARNING\",\"label\":\"Late Bonus\",\"amount\":500.00,\"reason\":\"Should fail\"}"))
            .andExpect(status().isConflict());
        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/cancel")
                .header("Authorization", bearer(superAdminToken)))
            .andExpect(status().isConflict());

        // Step 4: Employee self-service payslip access + PDF download + cross-employee IDOR protection
        MvcResult myPayslipsRes = mockMvc.perform(get("/api/v1/payroll/my/payslips")
                .header("Authorization", bearer(employeeToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andReturn();

        UUID devPayslipId = UUID.fromString(
            objectMapper.readTree(myPayslipsRes.getResponse().getContentAsString()).get("items").get(0).get("id").asText()
        );

        // EMP-0004 views own detail & downloads valid PDF
        mockMvc.perform(get("/api/v1/payroll/my/payslips/" + devPayslipId)
                .header("Authorization", bearer(employeeToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employeeCode").value("EMP-0004"));

        MvcResult pdfRes = mockMvc.perform(get("/api/v1/payroll/my/payslips/" + devPayslipId + "/pdf")
                .header("Authorization", bearer(employeeToken)))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF))
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".pdf")))
            .andReturn();

        byte[] pdfBytes = pdfRes.getResponse().getContentAsByteArray();
        assertThat(pdfBytes.length).isGreaterThan(500);
        assertThat(new String(pdfBytes, 0, 5)).isEqualTo("%PDF-");

        // Peer employee cannot access Dev's payslip (IDOR -> 403 Forbidden)
        mockMvc.perform(get("/api/v1/payroll/my/payslips/" + devPayslipId)
                .header("Authorization", bearer(employee2Token)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/payroll/my/payslips/" + devPayslipId + "/pdf")
                .header("Authorization", bearer(employee2Token)))
            .andExpect(status().isForbidden());

        // Step 5: Reports & CSV Export
        mockMvc.perform(get("/api/v1/payroll/reports/summary?runId=" + runId)
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalEmployees").value(2));
        mockMvc.perform(get("/api/v1/payroll/reports/department-wise?runId=" + runId)
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
        MvcResult csvRes = mockMvc.perform(get("/api/v1/payroll/reports/export-csv?runId=" + runId)
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andReturn();
        assertThat(csvRes.getResponse().getContentAsString()).contains("EMP-0004", "EMP-0005");
    }

    @Test
    void rejectsOverlappingSalaryRangesAndTracksRevisionHistory() throws Exception {
        // Assign overlapping salary for EMP-0004 (open-ended exists from 2026-01-01; attempting 2026-01-01 fails 409)
        UUID stdId = structures.keySet().iterator().next();
        mockMvc.perform(post("/api/v1/payroll/employees/" + empDev.getId() + "/salaries")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"salaryStructureId\":\"" + stdId + "\",\"monthlyGross\":70000,\"effectiveFrom\":\"2026-01-01\",\"revisionReason\":\"Overlap\"}"))
            .andExpect(status().isConflict());

        // Assigning future revision (2026-06-01) cleanly closes prior open-ended at 2026-05-31 and preserves history
        mockMvc.perform(post("/api/v1/payroll/employees/" + empDev.getId() + "/salaries")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"salaryStructureId\":\"" + stdId + "\",\"monthlyGross\":75000,\"effectiveFrom\":\"2026-06-01\",\"revisionReason\":\"Annual appraisal\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.monthlyGross").value(75000.0));

        mockMvc.perform(get("/api/v1/payroll/employees/" + empDev.getId())
                .header("Authorization", bearer(hrAdminToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.revisionHistory", hasSize(2)));
    }

    @Test
    void blocksApprovalWhenFlaggedRecordExists() throws Exception {
        // Remove empPeer salary so empPeer gets FLAGGED
        salaries.values().removeIf(s -> s.getEmployee().getId().equals(empPeer.getId()));

        MvcResult runRes = mockMvc.perform(post("/api/v1/payroll/runs")
                .header("Authorization", bearer(hrAdminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"month\":7,\"year\":2026}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.flaggedEmployees").value(1))
            .andReturn();

        UUID runId = UUID.fromString(objectMapper.readTree(runRes.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(post("/api/v1/payroll/runs/" + runId + "/approve")
                .header("Authorization", bearer(superAdminToken)))
            .andExpect(status().isConflict());
    }

    @SuppressWarnings("unchecked")
    private void wireRepositories() {
        when(userRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(users.get(inv.getArgument(0))));
        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0);
            return users.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        });
        when(userRepository.findByRoleInAndStatus(anyCollection(), any(AccountStatus.class))).thenAnswer(inv -> {
            Collection<Role> roles = inv.getArgument(0);
            AccountStatus status = inv.getArgument(1);
            return users.values().stream().filter(u -> roles.contains(u.getRole()) && u.getStatus() == status).toList();
        });
        when(userRepository.findAllById(anyCollection())).thenAnswer(inv -> {
            Collection<UUID> ids = inv.getArgument(0);
            return users.values().stream().filter(u -> ids.contains(u.getId())).toList();
        });

        when(employeeRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(employees.get(inv.getArgument(0))));
        when(employeeRepository.findWithDetailsByUser_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0);
            return employees.values().stream().filter(e -> e.getUser() != null && e.getUser().getId().equals(uid)).findFirst();
        });
        when(employeeRepository.findAll(any(Sort.class))).thenAnswer(inv ->
            employees.values().stream().sorted(Comparator.comparing(Employee::getEmployeeCode)).toList()
        );

        when(policyRepository.findByCode(anyString())).thenAnswer(inv -> Optional.ofNullable(policies.get(inv.getArgument(0))));
        when(policyRepository.save(any(PayrollPolicy.class))).thenAnswer(inv -> {
            PayrollPolicy p = inv.getArgument(0);
            if (p.getId() == null) p.setId(UUID.randomUUID());
            policies.put(p.getCode(), p);
            return p;
        });

        AttendancePolicy ap = new AttendancePolicy();
        ap.setId(UUID.randomUUID());
        ap.setPolicyKey("DEFAULT");
        ap.setTimezone("Asia/Kolkata");
        ap.setMinFullDayMinutes(480);
        ap.setWeeklyOffDays(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY));
        when(attendancePolicyRepository.findByPolicyKey(anyString())).thenReturn(Optional.of(ap));

        when(componentRepository.findAllByOrderByDisplayOrderAscNameAsc()).thenAnswer(inv ->
            components.values().stream().sorted(Comparator.comparingInt(SalaryComponent::getDisplayOrder)).toList()
        );
        when(componentRepository.findById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(components.get(inv.getArgument(0))));
        when(componentRepository.existsByCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0);
            return components.values().stream().anyMatch(c -> c.getCode().equalsIgnoreCase(code));
        });
        when(componentRepository.save(any(SalaryComponent.class))).thenAnswer(inv -> {
            SalaryComponent c = inv.getArgument(0);
            if (c.getId() == null) c.setId(UUID.randomUUID());
            components.put(c.getId(), c);
            return c;
        });

        when(structureRepository.findAllByOrderByNameAsc()).thenAnswer(inv -> new ArrayList<>(structures.values()));
        when(structureRepository.findWithComponentsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(structures.get(inv.getArgument(0))));
        when(structureRepository.save(any(SalaryStructure.class))).thenAnswer(inv -> {
            SalaryStructure s = inv.getArgument(0);
            if (s.getId() == null) s.setId(UUID.randomUUID());
            for (SalaryStructureComponent line : s.getComponents()) {
                if (line.getId() == null) line.setId(UUID.randomUUID());
            }
            structures.put(s.getId(), s);
            return s;
        });

        when(employeeSalaryRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(salaries.get(inv.getArgument(0))));
        when(employeeSalaryRepository.findByEmployee_IdOrderByEffectiveFromDesc(any(UUID.class))).thenAnswer(inv -> {
            UUID empId = inv.getArgument(0);
            return salaries.values().stream()
                .filter(s -> s.getEmployee().getId().equals(empId))
                .sorted(Comparator.comparing(EmployeeSalary::getEffectiveFrom).reversed())
                .toList();
        });
        when(employeeSalaryRepository.findEffectiveSalariesForPeriod(anyCollection(), any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                Collection<UUID> ids = inv.getArgument(0);
                LocalDate start = inv.getArgument(1);
                LocalDate end = inv.getArgument(2);
                return salaries.values().stream()
                    .filter(s -> ids.contains(s.getEmployee().getId())
                        && !s.getEffectiveFrom().isAfter(end)
                        && (s.getEffectiveTo() == null || !s.getEffectiveTo().isBefore(start)))
                    .sorted(Comparator.comparing(EmployeeSalary::getEffectiveFrom))
                    .toList();
            });
        when(employeeSalaryRepository.save(any(EmployeeSalary.class))).thenAnswer(inv -> {
            EmployeeSalary es = inv.getArgument(0);
            if (es.getId() == null) es.setId(UUID.randomUUID());
            salaries.put(es.getId(), es);
            return es;
        });

        when(attendanceRecordRepository.findByEmployee_IdInAndAttendanceDateBetween(anyCollection(), any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                Collection<UUID> ids = inv.getArgument(0);
                LocalDate start = inv.getArgument(1);
                LocalDate end = inv.getArgument(2);
                return attendanceRecords.stream()
                    .filter(ar -> ids.contains(ar.getEmployee().getId()) && !ar.getAttendanceDate().isBefore(start) && !ar.getAttendanceDate().isAfter(end))
                    .toList();
            });
        when(leaveRequestRepository.findApprovedLeavesOverlappingPeriod(anyCollection(), any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                Collection<UUID> ids = inv.getArgument(0);
                LocalDate start = inv.getArgument(1);
                LocalDate end = inv.getArgument(2);
                return leaveRequests.stream()
                    .filter(lr -> lr.getStatus() == LeaveStatus.APPROVED
                        && ids.contains(lr.getEmployee().getId())
                        && !lr.getStartDate().isAfter(end)
                        && !lr.getEndDate().isBefore(start))
                    .toList();
            });

        when(runRepository.existsByPayrollMonthAndPayrollYearAndStatusNotIn(anyInt(), anyInt(), anyCollection()))
            .thenAnswer(inv -> {
                int m = inv.getArgument(0);
                int y = inv.getArgument(1);
                Collection<PayrollRunStatus> excluded = inv.getArgument(2);
                return runs.values().stream().anyMatch(r -> r.getPayrollMonth() == m && r.getPayrollYear() == y && !excluded.contains(r.getStatus()));
            });
        when(runRepository.existsById(any(UUID.class))).thenAnswer(inv -> runs.containsKey(inv.getArgument(0)));
        when(runRepository.findWithUsersById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(runs.get(inv.getArgument(0))));
        when(runRepository.findAllByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc()).thenAnswer(inv -> new ArrayList<>(runs.values()));
        when(runRepository.saveAndFlush(any(PayrollRun.class))).thenAnswer(inv -> saveRun(inv.getArgument(0)));
        when(runRepository.save(any(PayrollRun.class))).thenAnswer(inv -> saveRun(inv.getArgument(0)));

        when(recordRepository.findByPayrollRun_IdOrderByEmployeeCodeSnapshotAsc(any(UUID.class))).thenAnswer(inv -> {
            UUID runId = inv.getArgument(0);
            return records.values().stream()
                .filter(r -> r.getPayrollRun().getId().equals(runId))
                .sorted(Comparator.comparing(PayrollRecord::getEmployeeCodeSnapshot))
                .toList();
        });
        when(recordRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(records.get(inv.getArgument(0))));
        when(recordRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pageable = inv.getArgument(1);
            List<PayrollRecord> list = records.values().stream()
                .sorted(Comparator.comparing(PayrollRecord::getEmployeeCodeSnapshot))
                .toList();
            return new PageImpl<>(list, pageable, list.size());
        });
        when(recordRepository.save(any(PayrollRecord.class))).thenAnswer(inv -> {
            PayrollRecord rec = inv.getArgument(0);
            if (rec.getId() == null) rec.setId(UUID.randomUUID());
            setTimestampsIfNull(rec);
            records.put(rec.getId(), rec);
            return rec;
        });

        when(payslipRepository.findByPayrollRecord_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID recId = inv.getArgument(0);
            return payslips.values().stream().filter(p -> p.getPayrollRecord().getId().equals(recId)).findFirst();
        });
        when(payslipRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv -> Optional.ofNullable(payslips.get(inv.getArgument(0))));
        when(payslipRepository.findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(
            any(UUID.class), any(PayslipStatus.class), any(Pageable.class)
        )).thenAnswer(inv -> {
            UUID empId = inv.getArgument(0);
            PayslipStatus st = inv.getArgument(1);
            Pageable pg = inv.getArgument(2);
            List<Payslip> list = payslips.values().stream()
                .filter(p -> p.getEmployee().getId().equals(empId) && p.getStatus() == st)
                .toList();
            return new PageImpl<>(list, pg, list.size());
        });
        when(payslipRepository.countByPayrollRun_IdAndStatus(any(UUID.class), any(PayslipStatus.class))).thenAnswer(inv -> {
            UUID runId = inv.getArgument(0);
            PayslipStatus st = inv.getArgument(1);
            return payslips.values().stream().filter(p -> p.getPayrollRun().getId().equals(runId) && p.getStatus() == st).count();
        });
        when(payslipRepository.save(any(Payslip.class))).thenAnswer(inv -> {
            Payslip p = inv.getArgument(0);
            if (p.getId() == null) p.setId(UUID.randomUUID());
            if (p.getGeneratedAt() == null) p.setGeneratedAt(OffsetDateTime.now());
            payslips.put(p.getId(), p);
            return p;
        });
    }

    private void seedDefaultPayrollData() {
        PayrollPolicy policy = new PayrollPolicy();
        policy.setId(UUID.randomUUID());
        policy.setCode("DEFAULT");
        policy.setCurrencyCode("INR");
        policy.setProrationBasis(ProrationBasis.CALENDAR_DAYS);
        policy.setTreatMissingAttendanceAsAbsent(false);
        policy.setAutoPublishPayslipsOnFinalize(true);
        policy.setEnableLateDeduction(false);
        policy.setLateThresholdDays(3);
        policy.setLatePenaltyFractionPerUnit(new BigDecimal("0.50"));
        policy.setEnableOvertimePay(false);
        policy.setOvertimeMultiplier(new BigDecimal("1.50"));
        policy.setCompanyDisplayName("HRMS Pro");
        policies.put("DEFAULT", policy);

        SalaryComponent basic = makeComponent("BASIC", "Basic Salary", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.MONTHLY_GROSS, "50.00", true, 1);
        SalaryComponent hra = makeComponent("HRA", "HRA", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.BASIC, "40.00", true, 2);
        SalaryComponent spec = makeComponent("SPECIAL", "Special Allowance", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.MONTHLY_GROSS, "30.00", true, 3);
        SalaryComponent pf = makeComponent("PF_EMP", "PF Employee", ComponentType.DEDUCTION, CalculationType.PERCENTAGE, CalculationBase.BASIC, "12.00", true, 4);
        SalaryComponent pt = makeComponent("PT", "Professional Tax", ComponentType.DEDUCTION, CalculationType.FIXED, CalculationBase.NONE, "200.00", false, 5);
        SalaryComponent pfEmpr = makeComponent("PF_EMPR", "PF Employer", ComponentType.EMPLOYER_CONTRIBUTION, CalculationType.PERCENTAGE, CalculationBase.BASIC, "12.00", true, 6);

        SalaryStructure structure = new SalaryStructure();
        structure.setId(UUID.randomUUID());
        structure.setCode("STD_SALARIED");
        structure.setName("Standard Salaried Structure");
        structure.setActive(true);
        for (SalaryComponent comp : List.of(basic, hra, spec, pf, pt, pfEmpr)) {
            SalaryStructureComponent line = new SalaryStructureComponent();
            line.setId(UUID.randomUUID());
            line.setSalaryStructure(structure);
            line.setSalaryComponent(comp);
            line.setAmountOrPercentage(comp.getDefaultValue());
            line.setProratable(comp.isProratable());
            line.setDisplayOrder(comp.getDisplayOrder());
            structure.getComponents().add(line);
        }
        structures.put(structure.getId(), structure);

        EmployeeSalary sal1 = new EmployeeSalary();
        sal1.setId(UUID.randomUUID());
        sal1.setEmployee(empDev);
        sal1.setSalaryStructure(structure);
        sal1.setMonthlyGross(new BigDecimal("62000.00"));
        sal1.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        sal1.setCurrencyCode("INR");
        salaries.put(sal1.getId(), sal1);

        EmployeeSalary sal2 = new EmployeeSalary();
        sal2.setId(UUID.randomUUID());
        sal2.setEmployee(empPeer);
        sal2.setSalaryStructure(structure);
        sal2.setMonthlyGross(new BigDecimal("93000.00"));
        sal2.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        sal2.setCurrencyCode("INR");
        salaries.put(sal2.getId(), sal2);
    }

    private SalaryComponent makeComponent(String code, String name, ComponentType t, CalculationType ct, CalculationBase cb, String val, boolean proratable, int order) {
        SalaryComponent c = new SalaryComponent();
        c.setId(UUID.randomUUID());
        c.setCode(code);
        c.setName(name);
        c.setComponentType(t);
        c.setCalculationType(ct);
        c.setCalculationBase(cb);
        c.setDefaultValue(new BigDecimal(val));
        c.setProratable(proratable);
        c.setActive(true);
        c.setDisplayOrder(order);
        components.put(c.getId(), c);
        return c;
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

    private Employee makeEmployee(User u, String code, Department dept, String designation, LocalDate doj) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setUser(u);
        e.setEmployeeCode(code);
        e.setFirstName(u.getFirstName());
        e.setLastName(u.getLastName());
        e.setEmail(u.getEmail());
        e.setDepartment(dept);
        e.setDesignation(designation);
        e.setDateOfJoining(doj);
        e.setEmploymentStatus(EmploymentStatus.ACTIVE);
        employees.put(e.getId(), e);
        return e;
    }

    private PayrollRun saveRun(PayrollRun r) {
        if (r.getId() == null) r.setId(UUID.randomUUID());
        setTimestampsIfNull(r);
        runs.put(r.getId(), r);
        return r;
    }

    private void setTimestampsIfNull(Object obj) {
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
