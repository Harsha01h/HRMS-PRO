package com.hrmspro.modules.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.attendance.config.AttendanceClockConfig;
import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.PasswordResetService;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.helpdesk.repository.SLAPolicyRepository;
import com.hrmspro.modules.helpdesk.repository.TicketCategoryRepository;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.leave.repository.LeaveTypeRepository;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.repository.PayrollPolicyRepository;
import com.hrmspro.modules.settings.controller.SettingsController;
import com.hrmspro.modules.settings.domain.Holiday;
import com.hrmspro.modules.settings.domain.OrganizationSetting;
import com.hrmspro.modules.settings.domain.SettingsAuditLog;
import com.hrmspro.modules.settings.domain.UserPreference;
import com.hrmspro.modules.settings.repository.HolidayRepository;
import com.hrmspro.modules.settings.repository.OrganizationSettingRepository;
import com.hrmspro.modules.settings.repository.SettingsAuditLogRepository;
import com.hrmspro.modules.settings.repository.UserPreferenceRepository;
import com.hrmspro.modules.settings.service.SettingsService;
import com.hrmspro.modules.team.controller.MyTeamController;
import com.hrmspro.modules.team.service.MyTeamService;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.mapper.UserMapper;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {SettingsController.class, MyTeamController.class})
@ActiveProfiles("test")
@EnableConfigurationProperties({AttendanceProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    AttendanceClockConfig.class,
    UserMapper.class,
    RefreshTokenService.class,
    PasswordResetService.class,
    TokenHashService.class,
    SettingsService.class,
    MyTeamService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class SettingsAndTeamSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private MyTeamService myTeamService;

    @MockBean private OrganizationSettingRepository orgSettingRepository;
    @MockBean private HolidayRepository holidayRepository;
    @MockBean private UserPreferenceRepository preferenceRepository;
    @MockBean private SettingsAuditLogRepository auditLogRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private AttendancePolicyRepository attendancePolicyRepository;
    @MockBean private PayrollPolicyRepository payrollPolicyRepository;
    @MockBean private LeaveTypeRepository leaveTypeRepository;
    @MockBean private DocumentCategoryRepository documentCategoryRepository;
    @MockBean private SLAPolicyRepository slaPolicyRepository;
    @MockBean private TicketCategoryRepository ticketCategoryRepository;
    @MockBean private EmployeeRepository employeeRepository;
    @MockBean private DepartmentRepository departmentRepository;
    @MockBean private AttendanceRecordRepository attendanceRepository;
    @MockBean private LeaveRequestRepository leaveRequestRepository;
    @MockBean private RefreshTokenRepository refreshTokenRepository;
    @MockBean private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final Map<UUID, Department> departments = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employees = new ConcurrentHashMap<>();
    private final Map<String, OrganizationSetting> orgSettings = new ConcurrentHashMap<>();
    private final Map<UUID, Holiday> holidays = new ConcurrentHashMap<>();
    private final Map<UUID, UserPreference> preferences = new ConcurrentHashMap<>();
    private final List<SettingsAuditLog> auditLogs = new CopyOnWriteArrayList<>();

    private User superAdmin;
    private User hrAdmin;
    private User managerUser;
    private User emp1User;
    private User empSubUser;
    private User finEmpUser;

    private Employee managerEmp;
    private Employee emp1;
    private Employee empSub;
    private Employee finEmp;

    private String superToken;
    private String hrToken;
    private String managerToken;
    private String emp1Token;

    @BeforeEach
    void setUp() {
        users.clear();
        departments.clear();
        employees.clear();
        orgSettings.clear();
        holidays.clear();
        preferences.clear();
        auditLogs.clear();

        superAdmin = makeUser("admin@hrmspro.com", Role.SUPER_ADMIN, "Riya", "Admin", "Executive");
        hrAdmin = makeUser("hr@hrmspro.com", Role.HR_ADMIN, "Kabir", "Mehta", "People Ops");
        managerUser = makeUser("mgr@hrmspro.com", Role.SENIOR_MANAGER, "Ananya", "Rao", "Engineering");
        emp1User = makeUser("emp1@hrmspro.com", Role.EMPLOYEE, "Dev", "Khanna", "Engineering");
        empSubUser = makeUser("sub@hrmspro.com", Role.EMPLOYEE, "Tara", "Sen", "Engineering");
        finEmpUser = makeUser("fin@hrmspro.com", Role.EMPLOYEE, "Neha", "Verma", "Finance");

        Department engDept = makeDept("ENG", "Engineering", managerUser);
        Department finDept = makeDept("FIN", "Finance", null);

        managerEmp = makeEmp("EMP-0003", managerUser, engDept, null, LocalDate.of(1988, 6, 15));
        emp1 = makeEmp("EMP-0004", emp1User, engDept, managerEmp, LocalDate.now().plusDays(5).withYear(1995));
        empSub = makeEmp("EMP-0006", empSubUser, engDept, emp1, LocalDate.of(1998, 9, 10));
        finEmp = makeEmp("EMP-0005", finEmpUser, finDept, null, LocalDate.of(1992, 3, 2));

        superToken = jwtService.generateAccessToken(superAdmin);
        hrToken = jwtService.generateAccessToken(hrAdmin);
        managerToken = jwtService.generateAccessToken(managerUser);
        emp1Token = jwtService.generateAccessToken(emp1User);

        wireRepositories();
    }

    @Test
    void enforcesSettingsGovernanceSessionInvalidationAuditAndTeamHierarchySecurity() throws Exception {
        // 1. Unauthenticated denied
        mockMvc.perform(get("/api/v1/settings")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/team")).andExpect(status().isUnauthorized());

        // 2. Role restrictions: Employee & Senior Manager cannot alter org settings or admin users or view /team (employee)
        mockMvc.perform(put("/api/v1/settings/company")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"companyName":"Acme Ltd"}
                    """))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/settings/users")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/team")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());

        // 3. Super Admin updates company profile + general prefs (rejects invalid timezone cleanly)
        mockMvc.perform(put("/api/v1/settings/company")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"companyName":"HRMS Pro Global","contactEmail":"people@hrmspro.com","address":"Bengaluru"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.companyName").value("HRMS Pro Global"));

        mockMvc.perform(put("/api/v1/settings/general")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"timezone":"Invalid/Zone","currencyCode":"USD","dateFormat":"dd MMM yyyy","financialYearStartMonth":4,"excludeHolidaysFromLeave":true}
                    """))
            .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/settings/general")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"timezone":"Asia/Kolkata","currencyCode":"INR","dateFormat":"yyyy-MM-dd","financialYearStartMonth":4,"excludeHolidaysFromLeave":true}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dateFormat").value("yyyy-MM-dd"));

        // 4. Holidays: HR Admin creates, rejects duplicate, archives & restores
        MvcResult hRes = mockMvc.perform(post("/api/v1/settings/holidays")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Founders Day","holidayDate":"2026-10-02","holidayType":"COMPANY_OBSERVED","description":"Annual break","optionalHoliday":false,"active":true}
                    """))
            .andExpect(status().isCreated())
            .andReturn();
        String holidayId = readId(hRes);

        mockMvc.perform(post("/api/v1/settings/holidays")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Founders Day","holidayDate":"2026-10-02","holidayType":"COMPANY_OBSERVED","optionalHoliday":false,"active":true}
                    """))
            .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/settings/holidays/" + holidayId + "/archive")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.archived").value(true));

        mockMvc.perform(patch("/api/v1/settings/holidays/" + holidayId + "/restore")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.archived").value(false));

        // 5. Personal theme & notification preferences for Employee
        mockMvc.perform(put("/api/v1/settings/preferences")
                .header("Authorization", "Bearer " + emp1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"themePreference":"DARK","emailNotificationsEnabled":false,"notifyLeaveEvents":false,"notifyAttendanceEvents":true,"notifyPayrollEvents":true,"notifyRecruitmentEvents":false,"notifyDocumentEvents":true,"notifyHelpdeskEvents":true}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.themePreference").value("DARK"))
            .andExpect(jsonPath("$.notifyLeaveEvents").value(false));

        // 6. User Governance: HR Admin blocked from Super Admin user, Last Super Admin blocked, Role change invalidates JWT session
        mockMvc.perform(patch("/api/v1/settings/users/" + superAdmin.getId() + "/status")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"status":"SUSPENDED"}
                    """))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/settings/users/" + superAdmin.getId() + "/role")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"role":"HR_ADMIN"}
                    """))
            .andExpect(status().isConflict());

        // Super Admin promotes emp1User -> SENIOR_MANAGER: invalidates emp1Token IMMEDIATELY!
        mockMvc.perform(patch("/api/v1/settings/users/" + emp1User.getId() + "/role")
                .header("Authorization", "Bearer " + superToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"role":"SENIOR_MANAGER","reason":"Promoted to Tech Lead"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("SENIOR_MANAGER"));

        verify(refreshTokenRepository, atLeastOnce()).revokeAllActiveByUser(any(), any());

        // Old emp1Token MUST now fail with 401 Unauthorized due to incremented tokenVersion!
        mockMvc.perform(get("/api/v1/settings/preferences")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isUnauthorized());

        // HR Admin initiates password reset for empSubUser -> succeeds cleanly
        mockMvc.perform(post("/api/v1/settings/users/" + empSubUser.getId() + "/reset-password")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("sub@hrmspro.com"));

        // Audit logs capture company, general, holiday & user changes
        mockMvc.perform(get("/api/v1/settings/audit")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items[*].section", hasItem("USER_ADMINISTRATION")))
            .andExpect(jsonPath("$.items[*].section", hasItem("HOLIDAY_CALENDAR")));

        // 7. My Team workspace: Senior Manager sees direct + transitive ENG reports, excludes Finance finEmp, prevents cycles!
        mockMvc.perform(get("/api/v1/team")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].employeeCode", hasItem("EMP-0004")))
            .andExpect(jsonPath("$[*].employeeCode", hasItem("EMP-0006")))
            .andExpect(jsonPath("$[*].employeeCode", not(hasItem("EMP-0005"))));

        mockMvc.perform(get("/api/v1/team/hierarchy")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalNodesInHierarchy").value(3))
            .andExpect(jsonPath("$.circularCycleDetected").value(false));

        mockMvc.perform(get("/api/v1/team/summary")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalTeamMembers").value(2))
            .andExpect(jsonPath("$.pendingLeaveApprovalsCount").value(1))
            .andExpect(jsonPath("$.upcomingCelebrations[0].celebrationType").value("BIRTHDAY"));

        mockMvc.perform(get("/api/v1/team/leaves")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pendingCount").value(1));

        // Direct circular reporting guard test: setting managerEmp -> empSub creates cycle empSub -> emp1 -> managerEmp
        assertThatThrownBy(() -> myTeamService.validateNoCircularReporting(managerEmp.getId(), empSub.getId()))
            .isInstanceOf(ApiException.class)
            .hasMessageContaining("Circular");
        assertThat(auditLogs).isNotEmpty();
    }

    private void wireRepositories() {
        when(userRepository.findByEmailIgnoreCase(anyString()))
            .thenAnswer(inv -> users.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(inv.getArgument(0))).findFirst());
        when(userRepository.findById(any())).thenAnswer(inv -> Optional.ofNullable(users.get(inv.getArgument(0))));
        when(userRepository.findAll()).thenAnswer(inv -> users.values().stream().toList());
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            users.put(u.getId(), u);
            return u;
        });

        when(orgSettingRepository.findBySettingKey(OrganizationSetting.DEFAULT_KEY))
            .thenAnswer(inv -> Optional.ofNullable(orgSettings.get(OrganizationSetting.DEFAULT_KEY)));
        when(orgSettingRepository.save(any())).thenAnswer(inv -> {
            OrganizationSetting s = inv.getArgument(0);
            if (s.getId() == null) s.setId(UUID.randomUUID());
            orgSettings.put(s.getSettingKey(), s);
            return s;
        });

        when(attendancePolicyRepository.findByPolicyKey(anyString())).thenReturn(Optional.of(new AttendancePolicy()));
        when(payrollPolicyRepository.findAll()).thenReturn(List.of(new PayrollPolicy()));

        when(holidayRepository.save(any())).thenAnswer(inv -> {
            Holiday h = inv.getArgument(0);
            if (h.getId() == null) h.setId(UUID.randomUUID());
            holidays.put(h.getId(), h);
            return h;
        });
        when(holidayRepository.findById(any())).thenAnswer(inv -> Optional.ofNullable(holidays.get(inv.getArgument(0))));
        when(holidayRepository.findAllByOrderByHolidayDateAsc())
            .thenAnswer(inv -> holidays.values().stream().sorted(Comparator.comparing(Holiday::getHolidayDate)).toList());
        when(holidayRepository.existsByHolidayDateAndNameIgnoreCase(any(), anyString()))
            .thenAnswer(inv -> holidays.values().stream()
                .anyMatch(h -> h.getHolidayDate().equals(inv.getArgument(0)) && h.getName().equalsIgnoreCase(inv.getArgument(1))));

        when(preferenceRepository.findByUser_Id(any())).thenAnswer(inv -> Optional.ofNullable(preferences.get(inv.getArgument(0))));
        when(preferenceRepository.save(any())).thenAnswer(inv -> {
            UserPreference p = inv.getArgument(0);
            if (p.getId() == null) p.setId(UUID.randomUUID());
            preferences.put(p.getUser().getId(), p);
            return p;
        });

        when(auditLogRepository.save(any())).thenAnswer(inv -> {
            SettingsAuditLog a = inv.getArgument(0);
            if (a.getId() == null) a.setId(UUID.randomUUID());
            if (a.getPerformedAt() == null) a.setPerformedAt(OffsetDateTime.now());
            auditLogs.add(a);
            return a;
        });
        when(auditLogRepository.findAllByOrderByPerformedAtDesc(any(Pageable.class)))
            .thenAnswer(inv -> {
                Pageable p = inv.getArgument(0);
                List<SettingsAuditLog> sorted = auditLogs.stream()
                    .sorted(Comparator.comparing(SettingsAuditLog::getPerformedAt).reversed())
                    .toList();
                return new PageImpl<>(sorted, p, sorted.size());
            });

        when(departmentRepository.findByDepartmentHead_Id(any())).thenAnswer(inv -> {
            UUID headId = inv.getArgument(0);
            return departments.values().stream()
                .filter(d -> d.getDepartmentHead() != null && headId.equals(d.getDepartmentHead().getId()))
                .toList();
        });
        when(employeeRepository.findAllWithDetails()).thenAnswer(inv -> employees.values().stream().toList());

        AttendanceRecord rec = new AttendanceRecord();
        rec.setEmployee(emp1);
        rec.setAttendanceDate(LocalDate.now());
        rec.setStatus(AttendanceStatus.PRESENT);
        when(attendanceRepository.findByEmployee_IdInAndAttendanceDateBetween(anyCollection(), any(), any()))
            .thenReturn(List.of(rec));

        LeaveType lt = new LeaveType();
        lt.setName("Annual Leave");
        LeaveRequest lr = new LeaveRequest();
        lr.setId(UUID.randomUUID());
        lr.setEmployee(emp1);
        lr.setLeaveType(lt);
        lr.setStartDate(LocalDate.now().plusDays(3));
        lr.setEndDate(LocalDate.now().plusDays(4));
        lr.setTotalDays(new BigDecimal("2.0"));
        lr.setStatus(LeaveStatus.PENDING);
        lr.setReason("Family visit");
        when(leaveRequestRepository.countDistinctEmployeesOnApprovedLeaveForEmployees(anyCollection(), any())).thenReturn(0L);
        when(leaveRequestRepository.countByEmployee_IdInAndStatus(anyCollection(), any())).thenReturn(1L);
        when(leaveRequestRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(lr));
    }

    private User makeUser(String email, Role role, String first, String last, String dept) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setEmail(email);
        u.setPasswordHash("hashed");
        u.setFirstName(first);
        u.setLastName(last);
        u.setPhone("9999999999");
        u.setDesignation("Staff");
        u.setEmployeeId("EMP-" + Math.abs(email.hashCode()));
        u.setRole(role);
        u.setStatus(AccountStatus.ACTIVE);
        u.setDepartment(dept);
        users.put(u.getId(), u);
        return u;
    }

    private Department makeDept(String code, String name, User head) {
        Department d = new Department();
        d.setId(UUID.randomUUID());
        d.setDepartmentCode(code);
        d.setDepartmentName(name);
        d.setDepartmentHead(head);
        d.setStatus(DepartmentStatus.ACTIVE);
        departments.put(d.getId(), d);
        return d;
    }

    private Employee makeEmp(String code, User user, Department dept, Employee mgr, LocalDate dob) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode(code);
        e.setUser(user);
        e.setFirstName(user.getFirstName());
        e.setLastName(user.getLastName());
        e.setEmail(user.getEmail());
        e.setPhoneNumber("9999999999");
        e.setDesignation(user.getDesignation());
        e.setDepartment(dept);
        e.setReportingManager(mgr);
        e.setEmploymentStatus(EmploymentStatus.ACTIVE);
        e.setEmploymentType(EmploymentType.FULL_TIME);
        e.setDateOfJoining(LocalDate.of(2024, 1, 15));
        e.setDateOfBirth(dob);
        employees.put(e.getId(), e);
        return e;
    }

    private String readId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asText();
    }
}
