package com.hrmspro.modules.dashboard;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.dto.AttendancePolicyResponse;
import com.hrmspro.modules.attendance.dto.TodayAttendanceResponse;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.repository.DailyAttendanceTrendProjection;
import com.hrmspro.modules.attendance.repository.StatusAggregateProjection;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.dashboard.controller.DashboardController;
import com.hrmspro.modules.dashboard.domain.ActivityEvent;
import com.hrmspro.modules.dashboard.domain.ActivityEventType;
import com.hrmspro.modules.dashboard.repository.ActivityEventRepository;
import com.hrmspro.modules.dashboard.service.DashboardService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.dto.LeaveBalanceResponse;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.leave.service.LeaveService;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {DashboardController.class})
@ActiveProfiles("test")
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    DashboardService.class,
    DashboardModuleIntegrationTest.FixedClockConfig.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class DashboardModuleIntegrationTest {

    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-04T06:00:00Z"), ZoneId.of("UTC")); // 2026-12-04 IST
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private DepartmentRepository departmentRepository;

    @MockBean
    private AttendanceRecordRepository attendanceRecordRepository;

    @MockBean
    private AttendancePolicyRepository attendancePolicyRepository;

    @MockBean
    private LeaveRequestRepository leaveRequestRepository;

    @MockBean
    private ActivityEventRepository activityEventRepository;

    @MockBean
    private AttendanceService attendanceService;

    @MockBean
    private LeaveService leaveService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> usersById = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employeesByUserId = new ConcurrentHashMap<>();

    private User superAdminUser;
    private User hrAdminUser;
    private User managerUser;
    private User empUser;

    private Employee teamMemberEmp;
    private Employee financeEmp;
    private Department engDept;

    @BeforeEach
    void setUp() {
        usersById.clear();
        employeesByUserId.clear();

        superAdminUser = createUser("Riya", "Shah", "sa@test.local", Role.SUPER_ADMIN, "EMP-0001");
        hrAdminUser = createUser("Kabir", "Mehta", "hr@test.local", Role.HR_ADMIN, "EMP-0002");
        managerUser = createUser("Ananya", "Rao", "mgr@test.local", Role.SENIOR_MANAGER, "EMP-0003");
        empUser = createUser("Dev", "Khanna", "emp@test.local", Role.EMPLOYEE, "EMP-0004");
        User teamUser = createUser("Neha", "Verma", "neha@test.local", Role.EMPLOYEE, "EMP-0005");

        engDept = new Department();
        engDept.setId(UUID.randomUUID());
        engDept.setDepartmentName("Engineering");
        engDept.setDepartmentCode("ENG");
        engDept.setStatus(DepartmentStatus.ACTIVE);
        engDept.setDepartmentHead(managerUser);

        Department finDept = new Department();
        finDept.setId(UUID.randomUUID());
        finDept.setDepartmentName("Finance");
        finDept.setDepartmentCode("FIN");
        finDept.setStatus(DepartmentStatus.ACTIVE);

        Employee saEmp = createEmployee(superAdminUser, engDept, EmploymentStatus.ACTIVE, LocalDate.of(2025, 1, 15));
        createEmployee(hrAdminUser, engDept, EmploymentStatus.ACTIVE, LocalDate.of(2025, 1, 15));
        Employee mgrEmp = createEmployee(managerUser, engDept, EmploymentStatus.ACTIVE, LocalDate.of(2025, 1, 15));
        financeEmp = createEmployee(empUser, finDept, EmploymentStatus.ACTIVE, LocalDate.of(2026, 11, 10));
        teamMemberEmp = createEmployee(teamUser, engDept, EmploymentStatus.ACTIVE, LocalDate.of(2026, 12, 1));
        teamMemberEmp.setReportingManager(mgrEmp);
        saEmp.setReportingManager(null);

        AttendancePolicy policy = new AttendancePolicy();
        policy.setTimezone("Asia/Kolkata");
        when(attendancePolicyRepository.findByPolicyKey(anyString())).thenReturn(Optional.of(policy));

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        });
        when(employeeRepository.findWithDetailsByUser_Id(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(employeesByUserId.get(inv.getArgument(0, UUID.class)))
        );
        when(departmentRepository.findByDepartmentHead_Id(any(UUID.class))).thenAnswer(inv ->
            inv.getArgument(0, UUID.class).equals(managerUser.getId()) ? List.of(engDept) : List.of()
        );

        AttendancePolicyResponse polRes = new AttendancePolicyResponse(
            "DEFAULT", "Asia/Kolkata", LocalTime.of(9, 30), LocalTime.of(18, 30),
            15, 480, 240, Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY), OffsetDateTime.now()
        );
        when(attendanceService.getMyToday(any())).thenReturn(new TodayAttendanceResponse(
            LocalDate.of(2026, 12, 4), "Asia/Kolkata", false, false, true, false,
            "NOT_CHECKED_IN", null, polRes
        ));
        when(leaveService.getMyBalances(anyInt(), any())).thenReturn(List.of(
            new LeaveBalanceResponse(
                UUID.randomUUID(), financeEmp.getId(), "EMP-0004", "Dev Khanna",
                finDept.getId(), "Finance", UUID.randomUUID(), "CASUAL", "Casual Leave", true,
                2026, new BigDecimal("12.0"), new BigDecimal("1.0"), BigDecimal.ZERO,
                new BigDecimal("11.0"), new BigDecimal("11.0"), null, null, null
            )
        ));
    }

    @Test
    void unauthenticatedAndForbiddenRoleBoundariesEnforced() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/summary")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/dashboard/attendance-trends")).andExpect(status().isUnauthorized());

        String empToken = jwtService.generateAccessToken(empUser);
        String mgrToken = jwtService.generateAccessToken(managerUser);

        // Employee & Senior Manager forbidden from org-wide distribution & growth endpoints -> 403
        mockMvc.perform(get("/api/v1/dashboard/department-distribution").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/dashboard/employee-growth").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/dashboard/department-distribution").header("Authorization", "Bearer " + mgrToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/dashboard/employee-growth").header("Authorization", "Bearer " + mgrToken))
            .andExpect(status().isForbidden());

        // Bad date range -> 400 Bad Request
        mockMvc.perform(get("/api/v1/dashboard/attendance-trends?startDate=2026-12-10&endDate=2026-12-01")
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isBadRequest());
    }

    @Test
    void emptyDatabaseAndZeroDenominatorSafeHandling() throws Exception {
        String saToken = jwtService.generateAccessToken(superAdminUser);

        when(employeeRepository.count()).thenReturn(0L);
        when(employeeRepository.countByEmploymentStatus(any())).thenReturn(0L);
        when(departmentRepository.count()).thenReturn(0L);
        when(departmentRepository.countByStatus(any())).thenReturn(0L);
        when(attendanceRecordRepository.aggregateStatusSummary(any(), any())).thenReturn(List.of());
        when(attendanceRecordRepository.aggregateStatusSummaryByEmployee(any(), any(), any())).thenReturn(List.of());
        when(leaveRequestRepository.countDistinctEmployeesOnApprovedLeave(any())).thenReturn(0L);
        when(leaveRequestRepository.countByStatus(any())).thenReturn(0L);
        when(leaveRequestRepository.countByEmployee_IdAndStatus(any(), any())).thenReturn(0L);
        when(employeeRepository.countByCreatedAtGreaterThanEqual(any())).thenReturn(0L);

        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + saToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.adminMetrics.totalEmployees").value(0))
            .andExpect(jsonPath("$.adminMetrics.attendanceRateAvailable").value(false))
            .andExpect(jsonPath("$.adminMetrics.attendancePercentage").value(0.0));
    }

    @Test
    void roleSpecificSummariesTrendsDistributionGrowthActivityAndUpcomingLeaves() throws Exception {
        String saToken = jwtService.generateAccessToken(superAdminUser);
        String mgrToken = jwtService.generateAccessToken(managerUser);
        String empToken = jwtService.generateAccessToken(empUser);

        when(employeeRepository.count()).thenReturn(5L);
        when(employeeRepository.countByEmploymentStatus(EmploymentStatus.ACTIVE)).thenReturn(4L);
        when(employeeRepository.countByEmploymentStatus(EmploymentStatus.INACTIVE)).thenReturn(1L);
        when(employeeRepository.countByEmploymentStatus(EmploymentStatus.TERMINATED)).thenReturn(0L);
        when(employeeRepository.countByEmploymentStatus(EmploymentStatus.ON_LEAVE)).thenReturn(0L);
        when(departmentRepository.count()).thenReturn(2L);
        when(departmentRepository.countByStatus(DepartmentStatus.ACTIVE)).thenReturn(2L);
        when(employeeRepository.countByCreatedAtGreaterThanEqual(any())).thenReturn(2L);

        when(attendanceRecordRepository.aggregateStatusSummary(any(), any())).thenReturn(List.of(
            statusProj(AttendanceStatus.PRESENT, 3L, 1440L),
            statusProj(AttendanceStatus.LATE, 1L, 500L),
            statusProj(AttendanceStatus.ON_LEAVE, 1L, 0L)
        ));
        when(leaveRequestRepository.countDistinctEmployeesOnApprovedLeave(any())).thenReturn(1L);
        when(leaveRequestRepository.countByStatus(LeaveStatus.PENDING)).thenReturn(2L);
        when(leaveRequestRepository.countByStatus(LeaveStatus.APPROVED)).thenReturn(3L);
        when(leaveRequestRepository.countByStatus(LeaveStatus.REJECTED)).thenReturn(1L);

        // Manager & Employee attendance & leave stubs
        when(employeeRepository.findTeamEmployeeIdsByManagerUserId(managerUser.getId()))
            .thenReturn(List.of(teamMemberEmp.getId()));
        when(employeeRepository.countByIdInAndEmploymentStatus(any(), any())).thenReturn(1L);
        when(attendanceRecordRepository.aggregateStatusSummaryForEmployees(anyCollection(), any(), any()))
            .thenReturn(List.of(statusProj(AttendanceStatus.PRESENT, 1L, 480L)));
        when(attendanceRecordRepository.aggregateStatusSummaryByEmployee(any(), any(), any()))
            .thenReturn(List.of(statusProj(AttendanceStatus.PRESENT, 2L, 960L), statusProj(AttendanceStatus.HALF_DAY, 1L, 240L)));
        when(leaveRequestRepository.countDistinctEmployeesOnApprovedLeaveForEmployees(anyCollection(), any())).thenReturn(0L);
        when(leaveRequestRepository.countByEmployee_IdInAndStatus(anyCollection(), any())).thenReturn(1L);
        when(leaveRequestRepository.countByEmployee_IdAndStatus(any(), any())).thenReturn(1L);

        // SUPER_ADMIN summary includes adminMetrics (100% month attendance, 5 employees, 2 depts, 1 onLeaveToday)
        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + saToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("SUPER_ADMIN"))
            .andExpect(jsonPath("$.adminMetrics.totalEmployees").value(5))
            .andExpect(jsonPath("$.adminMetrics.activeEmployees").value(4))
            .andExpect(jsonPath("$.adminMetrics.presentToday").value(4))
            .andExpect(jsonPath("$.adminMetrics.onLeaveToday").value(1))
            .andExpect(jsonPath("$.adminMetrics.attendancePercentage").value(100.0))
            .andExpect(jsonPath("$.adminMetrics.pendingLeaveRequests").value(2));

        // SENIOR_MANAGER summary returns managerMetrics scoped to teamSize=1 and hides adminMetrics
        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.adminMetrics").doesNotExist())
            .andExpect(jsonPath("$.managerMetrics.teamSize").value(1))
            .andExpect(jsonPath("$.managerMetrics.attendancePercentage").value(100.0));

        // EMPLOYEE summary returns personal metrics only (2 PRESENT + 0.5 HALF_DAY = 2.5/3 = 83.33%)
        mockMvc.perform(get("/api/v1/dashboard/summary").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.adminMetrics").doesNotExist())
            .andExpect(jsonPath("$.managerMetrics").doesNotExist())
            .andExpect(jsonPath("$.employeeMetrics.employeeCode").value("EMP-0004"))
            .andExpect(jsonPath("$.employeeMetrics.monthlyAttendancePercentage").value(83.33))
            .andExpect(jsonPath("$.employeeMetrics.leaveBalances", hasSize(1)));

        // Weekly attendance trends -> 7 daily buckets
        when(attendanceRecordRepository.aggregateDailyTrends(any(), any())).thenReturn(List.of(
            trendProj(LocalDate.of(2026, 12, 3), 3L, 1L, 0L, 0L, 1L, 1920L)
        ));
        mockMvc.perform(get("/api/v1/dashboard/attendance-trends?days=7").header("Authorization", "Bearer " + saToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.points", hasSize(7)))
            .andExpect(jsonPath("$.totalPresent").value(3))
            .andExpect(jsonPath("$.totalOnLeave").value(1));

        // Department distribution + Employee growth for SUPER_ADMIN
        List<Object[]> distRows = new ArrayList<>();
        distRows.add(new Object[]{"ENG", "Engineering", 4L, 3L});
        distRows.add(new Object[]{"FIN", "Finance", 1L, 1L});
        when(employeeRepository.countDepartmentDistribution()).thenReturn(distRows);
        when(employeeRepository.findAllJoiningDatesOrdered()).thenReturn(List.of(
            LocalDate.of(2025, 1, 15), LocalDate.of(2026, 11, 10), LocalDate.of(2026, 12, 1)
        ));

        mockMvc.perform(get("/api/v1/dashboard/department-distribution").header("Authorization", "Bearer " + saToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].departmentCode").value("ENG"));

        mockMvc.perform(get("/api/v1/dashboard/employee-growth?months=6").header("Authorization", "Bearer " + saToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.points", hasSize(6)))
            .andExpect(jsonPath("$.points[5].cumulativeEmployees").value(3));

        // Recent activity + upcoming approved leave for Employee
        ActivityEvent empAct = new ActivityEvent();
        empAct.setId(UUID.randomUUID());
        empAct.setEventType(ActivityEventType.LEAVE_APPROVED);
        empAct.setTitle("Leave approved");
        empAct.setDescription("Casual Leave approved");
        empAct.setTargetEmployeeId(financeEmp.getId());
        empAct.setActionUrl("/leave");
        empAct.setOccurredAt(OffsetDateTime.now());
        when(activityEventRepository.findByTargetEmployeeIdOrderByOccurredAtDesc(any(), any()))
            .thenReturn(new PageImpl<>(List.of(empAct)));

        LeaveType lt = new LeaveType();
        lt.setCode("CASUAL");
        lt.setName("Casual Leave");
        LeaveRequest upcomingLeave = new LeaveRequest();
        upcomingLeave.setId(UUID.randomUUID());
        upcomingLeave.setEmployee(financeEmp);
        upcomingLeave.setLeaveType(lt);
        upcomingLeave.setStartDate(LocalDate.of(2026, 12, 10));
        upcomingLeave.setEndDate(LocalDate.of(2026, 12, 11));
        upcomingLeave.setTotalDays(new BigDecimal("2.0"));
        upcomingLeave.setStatus(LeaveStatus.APPROVED);
        when(leaveRequestRepository.findUpcomingApprovedLeavesForEmployees(anyCollection(), any(), any(), any(Pageable.class)))
            .thenReturn(List.of(upcomingLeave));

        mockMvc.perform(get("/api/v1/dashboard/recent-activity").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)));

        mockMvc.perform(get("/api/v1/dashboard/upcoming-events").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].totalDays").value(2.0));
    }

    private User createUser(String first, String last, String email, Role role, String code) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setFirstName(first);
        u.setLastName(last);
        u.setEmail(email);
        u.setRole(role);
        u.setEmployeeId(code);
        u.setDepartment("Engineering");
        u.setDesignation("Staff");
        u.setStatus(AccountStatus.ACTIVE);
        u.setPasswordHash("hashed");
        usersById.put(u.getId(), u);
        return u;
    }

    private Employee createEmployee(User u, Department dept, EmploymentStatus status, LocalDate joiningDate) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setUser(u);
        e.setEmployeeCode(u.getEmployeeId());
        e.setFirstName(u.getFirstName());
        e.setLastName(u.getLastName());
        e.setEmail(u.getEmail());
        e.setDepartment(dept);
        e.setDesignation("Staff");
        e.setEmploymentStatus(status);
        e.setDateOfJoining(joiningDate);
        employeesByUserId.put(u.getId(), e);
        return e;
    }

    private StatusAggregateProjection statusProj(AttendanceStatus st, long count, long mins) {
        return new StatusAggregateProjection() {
            @Override public AttendanceStatus getStatus() { return st; }
            @Override public Long getCount() { return count; }
            @Override public Long getTotalMinutes() { return mins; }
        };
    }

    private DailyAttendanceTrendProjection trendProj(
        LocalDate date,
        long present,
        long late,
        long halfDay,
        long absent,
        long onLeave,
        long mins
    ) {
        return new DailyAttendanceTrendProjection() {
            @Override public LocalDate getAttendanceDate() { return date; }
            @Override public Long getPresentCount() { return present; }
            @Override public Long getLateCount() { return late; }
            @Override public Long getHalfDayCount() { return halfDay; }
            @Override public Long getAbsentCount() { return absent; }
            @Override public Long getOnLeaveCount() { return onLeave; }
            @Override public Long getTotalWorkingMinutes() { return mins; }
        };
    }
}
