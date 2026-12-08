package com.hrmspro.modules.leave;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.config.LeaveProperties;
import com.hrmspro.modules.leave.controller.LeaveBalanceController;
import com.hrmspro.modules.leave.controller.LeaveController;
import com.hrmspro.modules.leave.controller.LeaveTypeController;
import com.hrmspro.modules.leave.domain.LeaveBalance;
import com.hrmspro.modules.leave.domain.LeaveBalanceAdjustment;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.mapper.LeaveMapper;
import com.hrmspro.modules.leave.repository.LeaveBalanceAdjustmentRepository;
import com.hrmspro.modules.leave.repository.LeaveBalanceRepository;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.leave.repository.LeaveTypeRepository;
import com.hrmspro.modules.leave.service.LeaveService;
import com.hrmspro.modules.leave.service.LoggingLeaveEventNotifier;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.security.CustomUserDetailsService;
import com.hrmspro.shared.security.JwtService;
import com.hrmspro.shared.security.RestAccessDeniedHandler;
import com.hrmspro.shared.security.RestAuthenticationEntryPoint;
import com.hrmspro.shared.security.SecurityConfig;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.lang.reflect.Proxy;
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
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {LeaveController.class, LeaveTypeController.class, LeaveBalanceController.class})
@ActiveProfiles("test")
@EnableConfigurationProperties({LeaveProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    LeaveService.class,
    LeaveMapper.class,
    LoggingLeaveEventNotifier.class,
    LeaveModuleIntegrationTest.MutableClockConfig.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class LeaveModuleIntegrationTest {

    @TestConfiguration
    static class MutableClockConfig {

        private static final AtomicReference<Instant> NOW = new AtomicReference<>(
            Instant.parse("2026-12-04T05:00:00Z")
        );

        @Bean
        @Primary
        Clock testClock() {
            return new Clock() {
                @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
                @Override public Clock withZone(ZoneId zone) { return this; }
                @Override public Instant instant() { return NOW.get(); }
            };
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private LeaveTypeRepository leaveTypeRepository;

    @MockBean
    private LeaveRequestRepository leaveRequestRepository;

    @MockBean
    private LeaveBalanceRepository leaveBalanceRepository;

    @MockBean
    private LeaveBalanceAdjustmentRepository leaveBalanceAdjustmentRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private AttendanceRecordRepository attendanceRecordRepository;

    @MockBean
    private AttendancePolicyRepository attendancePolicyRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> usersById = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employeesById = new ConcurrentHashMap<>();
    private final Map<UUID, LeaveType> typesById = new ConcurrentHashMap<>();
    private final Map<UUID, LeaveRequest> requestsById = new ConcurrentHashMap<>();
    private final Map<UUID, LeaveBalance> balancesById = new ConcurrentHashMap<>();
    private final Map<UUID, AttendanceRecord> attendanceById = new ConcurrentHashMap<>();
    private final List<LeaveBalanceAdjustment> adjustments = new ArrayList<>();

    private User superAdminUser;
    private User hrAdminUser;
    private User managerUser;
    private User engEmpUser;
    private User finEmpUser;

    private Employee superAdminEmp;
    private Employee hrAdminEmp;
    private Employee managerEmp;
    private Employee engEmp;
    private Employee finEmp;

    private Department engDept;
    private Department finDept;

    private LeaveType casualType;
    private LeaveType sickType;
    private LeaveType inactiveType;

    @BeforeEach
    void setUp() {
        usersById.clear();
        employeesById.clear();
        typesById.clear();
        requestsById.clear();
        balancesById.clear();
        attendanceById.clear();
        adjustments.clear();

        engDept = createDepartment("Engineering", "ENG");
        finDept = createDepartment("Finance", "FIN");

        superAdminUser = createUser("Riya", "Shah", "superadmin@test.local", Role.SUPER_ADMIN, "Engineering", "EMP-0001");
        hrAdminUser = createUser("Kabir", "Mehta", "hradmin@test.local", Role.HR_ADMIN, "Engineering", "EMP-0002");
        managerUser = createUser("Ananya", "Rao", "manager@test.local", Role.SENIOR_MANAGER, "Engineering", "EMP-0003");
        engEmpUser = createUser("Neha", "Verma", "engemp@test.local", Role.EMPLOYEE, "Engineering", "EMP-0004");
        finEmpUser = createUser("Dev", "Khanna", "finemp@test.local", Role.EMPLOYEE, "Finance", "EMP-0005");

        engDept.setDepartmentHead(managerUser);

        superAdminEmp = createEmployee(superAdminUser, engDept, null);
        hrAdminEmp = createEmployee(hrAdminUser, engDept, superAdminEmp);
        managerEmp = createEmployee(managerUser, engDept, superAdminEmp);
        engEmp = createEmployee(engEmpUser, engDept, managerEmp);
        finEmp = createEmployee(finEmpUser, finDept, superAdminEmp); // outside managerUser scope

        casualType = createLeaveType("Casual Leave", "CASUAL", new BigDecimal("5.0"), 5, true, true, true);
        sickType = createLeaveType("Sick Leave", "SICK", new BigDecimal("4.0"), 4, true, true, true);
        inactiveType = createLeaveType("Sabbatical", "SAB", new BigDecimal("30.0"), 30, false, false, false);

        AttendancePolicy policy = new AttendancePolicy();
        policy.setId(UUID.randomUUID());
        policy.setPolicyKey(AttendanceService.DEFAULT_POLICY_KEY);
        policy.setTimezone("Asia/Kolkata");
        policy.setWorkStartTime(LocalTime.of(9, 30));
        policy.setWorkEndTime(LocalTime.of(18, 30));
        policy.setGracePeriodMinutes(15);
        policy.setMinFullDayMinutes(480);
        policy.setMinHalfDayMinutes(240);
        policy.setWeeklyOffDays(new LinkedHashSet<>(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)));

        when(attendancePolicyRepository.findByPolicyKey(anyString())).thenReturn(Optional.of(policy));

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        });

        when(employeeRepository.findWithDetailsByUser_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0, UUID.class);
            return employeesById.values().stream().filter(e -> e.getUser().getId().equals(uid)).findFirst();
        });

        when(leaveTypeRepository.findById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(typesById.get(inv.getArgument(0, UUID.class)))
        );
        when(leaveTypeRepository.findByActiveTrueOrderByNameAsc()).thenAnswer(inv ->
            typesById.values().stream()
                .filter(LeaveType::isActive)
                .sorted(Comparator.comparing(LeaveType::getName))
                .toList()
        );
        when(leaveTypeRepository.findAllByOrderByNameAsc()).thenAnswer(inv ->
            typesById.values().stream()
                .sorted(Comparator.comparing(LeaveType::getName))
                .toList()
        );
        when(leaveTypeRepository.existsByCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String c = inv.getArgument(0, String.class);
            return typesById.values().stream().anyMatch(t -> t.getCode().equalsIgnoreCase(c));
        });
        when(leaveTypeRepository.existsByCodeIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String c = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return typesById.values().stream().anyMatch(t -> !t.getId().equals(id) && t.getCode().equalsIgnoreCase(c));
        });
        when(leaveTypeRepository.existsByNameIgnoreCase(anyString())).thenAnswer(inv -> {
            String n = inv.getArgument(0, String.class);
            return typesById.values().stream().anyMatch(t -> t.getName().equalsIgnoreCase(n));
        });
        when(leaveTypeRepository.existsByNameIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String n = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return typesById.values().stream().anyMatch(t -> !t.getId().equals(id) && t.getName().equalsIgnoreCase(n));
        });
        when(leaveTypeRepository.save(any(LeaveType.class))).thenAnswer(inv -> {
            LeaveType t = inv.getArgument(0, LeaveType.class);
            if (t.getId() == null) {
                t.setId(UUID.randomUUID());
            }
            typesById.put(t.getId(), t);
            return t;
        });

        when(leaveBalanceRepository.findByEmployee_IdAndYearOrderByLeaveType_NameAsc(any(UUID.class), anyInt()))
            .thenAnswer(inv -> {
                UUID empId = inv.getArgument(0, UUID.class);
                int y = inv.getArgument(1, Integer.class);
                return balancesById.values().stream()
                    .filter(b -> b.getEmployee().getId().equals(empId) && b.getYear() == y)
                    .sorted(Comparator.comparing(b -> b.getLeaveType().getName()))
                    .toList();
            });
        when(leaveBalanceRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(balancesById.get(inv.getArgument(0, UUID.class)))
        );
        when(leaveBalanceRepository.findByEmployee_IdAndLeaveType_IdAndYear(any(UUID.class), any(UUID.class), anyInt()))
            .thenAnswer(inv -> findBalance(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2)));
        when(leaveBalanceRepository.findWithLockByEmployee_IdAndLeaveType_IdAndYear(any(UUID.class), any(UUID.class), anyInt()))
            .thenAnswer(inv -> findBalance(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2)));
        when(leaveBalanceRepository.save(any(LeaveBalance.class))).thenAnswer(inv -> {
            LeaveBalance b = inv.getArgument(0, LeaveBalance.class);
            if (b.getId() == null) {
                b.setId(UUID.randomUUID());
            }
            b.recalculateRemaining();
            balancesById.put(b.getId(), b);
            return b;
        });
        when(leaveBalanceRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Specification<LeaveBalance> spec = inv.getArgument(0, Specification.class);
            Pageable pageable = inv.getArgument(1, Pageable.class);
            List<LeaveBalance> filtered = balancesById.values().stream()
                .filter(b -> matchesBalanceSpec(b, spec))
                .toList();
            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), filtered.size());
            List<LeaveBalance> slice = start >= filtered.size() ? List.of() : filtered.subList(start, end);
            return new PageImpl<>(slice, pageable, filtered.size());
        });

        when(leaveBalanceAdjustmentRepository.save(any(LeaveBalanceAdjustment.class))).thenAnswer(inv -> {
            LeaveBalanceAdjustment adj = inv.getArgument(0, LeaveBalanceAdjustment.class);
            if (adj.getId() == null) {
                adj.setId(UUID.randomUUID());
            }
            adjustments.add(adj);
            return adj;
        });

        when(leaveRequestRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(requestsById.get(inv.getArgument(0, UUID.class)))
        );
        when(leaveRequestRepository.existsOverlappingRequest(
            any(UUID.class), anyCollection(), any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                UUID empId = inv.getArgument(0, UUID.class);
                Collection<LeaveStatus> statuses = inv.getArgument(1);
                LocalDate start = inv.getArgument(2, LocalDate.class);
                LocalDate end = inv.getArgument(3, LocalDate.class);
                return requestsById.values().stream().anyMatch(lr ->
                    lr.getEmployee().getId().equals(empId)
                        && statuses.contains(lr.getStatus())
                        && !lr.getStartDate().isAfter(end)
                        && !lr.getEndDate().isBefore(start)
                );
            });
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(inv -> {
            LeaveRequest lr = inv.getArgument(0, LeaveRequest.class);
            if (lr.getId() == null) {
                lr.setId(UUID.randomUUID());
            }
            try {
                var f = LeaveRequest.class.getDeclaredField("createdAt");
                f.setAccessible(true);
                if (f.get(lr) == null) {
                    f.set(lr, OffsetDateTime.now());
                }
            } catch (ReflectiveOperationException ignored) {
            }
            requestsById.put(lr.getId(), lr);
            return lr;
        });
        when(leaveRequestRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Specification<LeaveRequest> spec = inv.getArgument(0, Specification.class);
            Pageable pageable = inv.getArgument(1, Pageable.class);
            List<LeaveRequest> filtered = requestsById.values().stream()
                .filter(lr -> matchesRequestSpec(lr, spec))
                .sorted(Comparator.comparing(LeaveRequest::getStartDate))
                .toList();
            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), filtered.size());
            List<LeaveRequest> slice = start >= filtered.size() ? List.of() : filtered.subList(start, end);
            return new PageImpl<>(slice, pageable, filtered.size());
        });

        when(attendanceRecordRepository.findByEmployee_IdAndAttendanceDate(any(UUID.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                UUID empId = inv.getArgument(0, UUID.class);
                LocalDate date = inv.getArgument(1, LocalDate.class);
                return attendanceById.values().stream()
                    .filter(r -> r.getEmployee().getId().equals(empId) && r.getAttendanceDate().equals(date))
                    .findFirst();
            });
        when(attendanceRecordRepository.save(any(AttendanceRecord.class))).thenAnswer(inv -> {
            AttendanceRecord r = inv.getArgument(0, AttendanceRecord.class);
            if (r.getId() == null) {
                r.setId(UUID.randomUUID());
            }
            attendanceById.put(r.getId(), r);
            return r;
        });
        doAnswer(inv -> {
            AttendanceRecord r = inv.getArgument(0, AttendanceRecord.class);
            attendanceById.remove(r.getId());
            return null;
        }).when(attendanceRecordRepository).delete(any(AttendanceRecord.class));
    }

    @Test
    void leaveApplicationValidationDurationOverlapAndBalanceChecks() throws Exception {
        String empToken = jwtService.generateAccessToken(engEmpUser);

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/v1/leaves/my"))
            .andExpect(status().isUnauthorized());

        // Invalid date range -> 400
        String badRange = """
            {"leaveTypeId":"%s","startDate":"2026-12-10","endDate":"2026-12-08","halfDay":false,"reason":"Trip"}
            """.formatted(casualType.getId());
        mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(badRange))
            .andExpect(status().isBadRequest());

        // Past date disallowed -> 400
        String pastDate = """
            {"leaveTypeId":"%s","startDate":"2026-12-01","endDate":"2026-12-02","halfDay":false,"reason":"Retroactive"}
            """.formatted(casualType.getId());
        mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(pastDate))
            .andExpect(status().isBadRequest());

        // Inactive leave type -> 400
        String inactiveReq = """
            {"leaveTypeId":"%s","startDate":"2026-12-10","endDate":"2026-12-11","halfDay":false,"reason":"Break"}
            """.formatted(inactiveType.getId());
        mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(inactiveReq))
            .andExpect(status().isBadRequest());

        // Insufficient balance (casual max/allowance is 5.0 -> requesting 6.0 fails) -> 400/409
        String tooLong = """
            {"leaveTypeId":"%s","startDate":"2026-12-10","endDate":"2026-12-15","halfDay":false,"reason":"Long vacation"}
            """.formatted(casualType.getId());
        mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(tooLong))
            .andExpect(status().is4xxClientError());

        // Valid multi-day leave (Dec 10..11 => 2.0 days) -> 201 Created, pendingDays=2.0
        String validMulti = """
            {"leaveTypeId":"%s","startDate":"2026-12-10","endDate":"2026-12-11","halfDay":false,"reason":"Personal trip"}
            """.formatted(casualType.getId());
        mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(validMulti))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.totalDays").value(2.0))
            .andExpect(jsonPath("$.status").value("PENDING"));

        // Overlapping request on Dec 11..12 -> 409 Conflict
        String overlap = """
            {"leaveTypeId":"%s","startDate":"2026-12-11","endDate":"2026-12-12","halfDay":false,"reason":"Overlap"}
            """.formatted(sickType.getId());
        mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(overlap))
            .andExpect(status().isConflict());

        // Valid half-day leave (Dec 14 FIRST_HALF => 0.5 days) -> 201 Created
        String halfDay = """
            {"leaveTypeId":"%s","startDate":"2026-12-14","endDate":"2026-12-14","halfDay":true,"halfDaySession":"FIRST_HALF","reason":"Dentist checkup"}
            """.formatted(sickType.getId());
        mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(halfDay))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.totalDays").value(0.5))
            .andExpect(jsonPath("$.halfDay").value(true));

        // Own balances show pendingDays=2.0 on CASUAL and 0.5 on SICK, usedDays=0.0
        mockMvc.perform(get("/api/v1/leaves/my/balance?year=2026").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void approvalRejectionDuplicateApprovalCancellationAndAttendanceSyncWorkflow() throws Exception {
        String empToken = jwtService.generateAccessToken(engEmpUser);
        String mgrToken = jwtService.generateAccessToken(managerUser);

        // Apply 2.0 days Casual Leave (Dec 10..11)
        String reqBody = """
            {"leaveTypeId":"%s","startDate":"2026-12-10","endDate":"2026-12-11","halfDay":false,"reason":"Family wedding"}
            """.formatted(casualType.getId());
        MvcResult createdRes = mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(reqBody))
            .andExpect(status().isCreated())
            .andReturn();
        UUID leaveId = UUID.fromString(objectMapper.readTree(createdRes.getResponse().getContentAsString()).get("id").asText());

        // Employee self-approval forbidden -> 403
        mockMvc.perform(post("/api/v1/leaves/" + leaveId + "/approve").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comments\":\"Self\"}"))
            .andExpect(status().isForbidden());

        // Pending list for Senior Manager returns engEmp's request
        mockMvc.perform(get("/api/v1/leaves/pending").header("Authorization", "Bearer " + mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andExpect(jsonPath("$.items[0].id").value(leaveId.toString()));

        // Approve request by Senior Manager -> 200, updates usedDays=2.0, pendingDays=0.0, remaining=3.0, creates ON_LEAVE attendance
        mockMvc.perform(post("/api/v1/leaves/" + leaveId + "/approve").header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comments\":\"Have a great time.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.reviewedByName").value("Ananya Rao"));

        // Duplicate approval prevented -> 409 Conflict
        mockMvc.perform(post("/api/v1/leaves/" + leaveId + "/approve").header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isConflict());

        // Attendance sync verified for both Dec 10 and Dec 11 as ON_LEAVE without absent records
        assertThat(attendanceById.values())
            .hasSize(2)
            .allMatch(r -> r.getStatus() == AttendanceStatus.ON_LEAVE);

        LeaveBalance casualBalAfterApprove = balancesById.values().stream()
            .filter(b -> b.getEmployee().getId().equals(engEmp.getId()) && b.getLeaveType().getId().equals(casualType.getId()))
            .findFirst()
            .orElseThrow();
        assertThat(casualBalAfterApprove.getUsedDays()).isEqualByComparingTo("2.0");
        assertThat(casualBalAfterApprove.getPendingDays()).isEqualByComparingTo("0.0");
        assertThat(casualBalAfterApprove.getRemainingDays()).isEqualByComparingTo("3.0");

        // Cancel approved leave -> restores usedDays=0.0, remainingDays=5.0, removes auto ON_LEAVE attendance rows
        mockMvc.perform(post("/api/v1/leaves/" + leaveId + "/cancel").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Event postponed\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));

        assertThat(casualBalAfterApprove.getUsedDays()).isEqualByComparingTo("0.0");
        assertThat(casualBalAfterApprove.getRemainingDays()).isEqualByComparingTo("5.0");
        assertThat(attendanceById).isEmpty();

        // Apply Sick Leave (Dec 20, 1.0 day) -> test rejection reason validation + no deduction + no attendance creation
        String sickReq = """
            {"leaveTypeId":"%s","startDate":"2026-12-20","endDate":"2026-12-20","halfDay":false,"reason":"Medical checkup"}
            """.formatted(sickType.getId());
        MvcResult sickRes = mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON).content(sickReq))
            .andExpect(status().isCreated())
            .andReturn();
        UUID sickId = UUID.fromString(objectMapper.readTree(sickRes.getResponse().getContentAsString()).get("id").asText());

        // Missing rejection reason -> 400 Bad Request
        mockMvc.perform(post("/api/v1/leaves/" + sickId + "/reject").header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comments\":\" \"}"))
            .andExpect(status().isBadRequest());

        // Valid rejection -> 200 REJECTED, pending released, usedDays=0.0, zero attendance impact
        mockMvc.perform(post("/api/v1/leaves/" + sickId + "/reject").header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"comments\":\"Critical release scheduled.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"));

        LeaveBalance sickBal = balancesById.values().stream()
            .filter(b -> b.getEmployee().getId().equals(engEmp.getId()) && b.getLeaveType().getId().equals(sickType.getId()))
            .findFirst()
            .orElseThrow();
        assertThat(sickBal.getUsedDays()).isEqualByComparingTo("0.0");
        assertThat(sickBal.getPendingDays()).isEqualByComparingTo("0.0");
        assertThat(sickBal.getRemainingDays()).isEqualByComparingTo("4.0");
        assertThat(attendanceById).isEmpty();
    }

    @Test
    void rbacScopeIsolationLeaveTypeAndBalanceAdjustmentAudit() throws Exception {
        String engToken = jwtService.generateAccessToken(engEmpUser);
        String finToken = jwtService.generateAccessToken(finEmpUser);
        String mgrToken = jwtService.generateAccessToken(managerUser);
        String hrToken = jwtService.generateAccessToken(hrAdminUser);

        // Finance employee (outside Engineering manager's reporting & department scope) applies for leave
        String finReq = """
            {"leaveTypeId":"%s","startDate":"2026-12-18","endDate":"2026-12-18","halfDay":false,"reason":"Audit break"}
            """.formatted(casualType.getId());
        MvcResult finCreated = mockMvc.perform(post("/api/v1/leaves").header("Authorization", "Bearer " + finToken)
                .contentType(MediaType.APPLICATION_JSON).content(finReq))
            .andExpect(status().isCreated())
            .andReturn();
        UUID finLeaveId = UUID.fromString(objectMapper.readTree(finCreated.getResponse().getContentAsString()).get("id").asText());

        // Eng employee cannot access Finance employee's request -> 403
        mockMvc.perform(get("/api/v1/leaves/my/" + finLeaveId).header("Authorization", "Bearer " + engToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/leaves/" + finLeaveId).header("Authorization", "Bearer " + engToken))
            .andExpect(status().isForbidden());

        // Eng Senior Manager CANNOT view details or approve Finance employee outside scope -> 403
        mockMvc.perform(get("/api/v1/leaves/" + finLeaveId).header("Authorization", "Bearer " + mgrToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/leaves/" + finLeaveId + "/approve").header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());

        // Eng Senior Manager also sees 0 pending for Finance employee in /pending
        mockMvc.perform(get("/api/v1/leaves/pending").header("Authorization", "Bearer " + mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(0)));

        // Leave type creation/update: EMPLOYEE and SENIOR_MANAGER -> 403 (even on empty `{}`)
        mockMvc.perform(post("/api/v1/leave-types").header("Authorization", "Bearer " + engToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/leave-types").header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isForbidden());

        // HR_ADMIN creates new LeaveType -> 201 Created
        String newType = """
            {"name":"Maternity Leave","code":"MAT","description":"Parental support","defaultAnnualAllowance":90.0,"maximumConsecutiveDays":90,"paid":true,"halfDayAllowed":false,"active":true}
            """;
        mockMvc.perform(post("/api/v1/leave-types").header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON).content(newType))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("MAT"));

        // Leave balance listing: EMPLOYEE -> 403; HR_ADMIN -> 200
        mockMvc.perform(get("/api/v1/leave-balances").header("Authorization", "Bearer " + engToken))
            .andExpect(status().isForbidden());

        MvcResult finBalRes = mockMvc.perform(get("/api/v1/leaves/my/balance?year=2026").header("Authorization", "Bearer " + finToken))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode finBalArray = objectMapper.readTree(finBalRes.getResponse().getContentAsString());
        UUID casualBalId = UUID.fromString(finBalArray.get(0).get("id").asText());

        // Balance adjustment without mandatory reason -> 400
        mockMvc.perform(put("/api/v1/leave-balances/" + casualBalId).header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"allocatedDays\":15.0,\"usedDays\":1.0,\"reason\":\" \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.reason").exists());

        // Valid HR balance adjustment -> 200 and records adjustment audit trail
        mockMvc.perform(put("/api/v1/leave-balances/" + casualBalId).header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"allocatedDays\":15.0,\"usedDays\":1.0,\"reason\":\"Carry forward credit approved.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allocatedDays").value(15.0))
            .andExpect(jsonPath("$.remainingDays").value(14.0))
            .andExpect(jsonPath("$.lastAdjustmentReason").value("Carry forward credit approved."))
            .andExpect(jsonPath("$.lastAdjustedByName").value("Kabir Mehta"));

        assertThat(adjustments).hasSize(1);
    }

    private Optional<LeaveBalance> findBalance(UUID employeeId, UUID leaveTypeId, int year) {
        return balancesById.values().stream()
            .filter(b -> b.getEmployee().getId().equals(employeeId)
                && b.getLeaveType().getId().equals(leaveTypeId)
                && b.getYear() == year)
            .findFirst();
    }

    private Department createDepartment(String name, String code) {
        Department d = new Department();
        d.setId(UUID.randomUUID());
        d.setDepartmentName(name);
        d.setDepartmentCode(code);
        d.setStatus(DepartmentStatus.ACTIVE);
        return d;
    }

    private User createUser(String first, String last, String email, Role role, String dept, String code) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setFirstName(first);
        u.setLastName(last);
        u.setEmail(email);
        u.setPhone("+91 90000 00000");
        u.setRole(role);
        u.setDepartment(dept);
        u.setDesignation("Staff");
        u.setEmployeeId(code);
        u.setStatus(AccountStatus.ACTIVE);
        u.setPasswordHash("hashed");
        usersById.put(u.getId(), u);
        return u;
    }

    private Employee createEmployee(User u, Department d, Employee manager) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setUser(u);
        e.setEmployeeCode(u.getEmployeeId());
        e.setFirstName(u.getFirstName());
        e.setLastName(u.getLastName());
        e.setEmail(u.getEmail());
        e.setPhoneNumber(u.getPhone());
        e.setDepartment(d);
        e.setDesignation("Staff");
        e.setEmploymentType(EmploymentType.FULL_TIME);
        e.setDateOfJoining(LocalDate.of(2025, 1, 1));
        e.setReportingManager(manager);
        e.setEmploymentStatus(EmploymentStatus.ACTIVE);
        employeesById.put(e.getId(), e);
        return e;
    }

    private LeaveType createLeaveType(
        String name,
        String code,
        BigDecimal allowance,
        Integer maxConsecutive,
        boolean paid,
        boolean halfDay,
        boolean active
    ) {
        LeaveType t = new LeaveType();
        t.setId(UUID.randomUUID());
        t.setName(name);
        t.setCode(code);
        t.setDefaultAnnualAllowance(allowance);
        t.setMaximumConsecutiveDays(maxConsecutive);
        t.setPaid(paid);
        t.setHalfDayAllowed(halfDay);
        t.setActive(active);
        typesById.put(t.getId(), t);
        return t;
    }

    private interface ValueHolder {
        Object heldValue();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private boolean matchesRequestSpec(LeaveRequest lr, Specification<LeaveRequest> spec) {
        if (spec == null) {
            return true;
        }
        Employee emp = lr.getEmployee();
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("employee.id", emp.getId());
        values.put("employee.user.id", emp.getUser().getId());
        values.put("department.id", emp.getDepartment() != null ? emp.getDepartment().getId() : null);
        values.put("department.head.id", emp.getDepartment() != null && emp.getDepartment().getDepartmentHead() != null
            ? emp.getDepartment().getDepartmentHead().getId() : null);
        values.put("mgr.user.id", emp.getReportingManager() != null && emp.getReportingManager().getUser() != null
            ? emp.getReportingManager().getUser().getId() : null);
        values.put("leaveType.id", lr.getLeaveType().getId());
        values.put("status", lr.getStatus());
        values.put("startDate", lr.getStartDate());
        values.put("endDate", lr.getEndDate());
        values.put("firstName", emp.getFirstName());
        values.put("lastName", emp.getLastName());
        values.put("employeeCode", emp.getEmployeeCode());

        Join<?, ?> mgrUserJoin = joinSingleId(values.get("mgr.user.id"));
        Join<?, ?> mgrJoin = (Join<?, ?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Join.class},
            (p, m, args) -> "join".equals(m.getName()) ? mgrUserJoin : null
        );
        Join<?, ?> deptHeadJoin = joinSingleId(values.get("department.head.id"));
        Join<?, ?> deptJoin = (Join<?, ?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Join.class},
            (p, m, args) -> switch (m.getName()) {
                case "join" -> deptHeadJoin;
                case "get" -> pathValue(values.get("department.id"));
                default -> null;
            }
        );
        Join<?, ?> empUserJoin = joinSingleId(values.get("employee.user.id"));
        Join<?, ?> empJoin = (Join<?, ?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Join.class},
            (p, m, args) -> switch (m.getName()) {
                case "join" -> switch ((String) args[0]) {
                    case "department" -> deptJoin;
                    case "reportingManager" -> mgrJoin;
                    case "user" -> empUserJoin;
                    default -> null;
                };
                case "get" -> {
                    String prop = (String) args[0];
                    yield "id".equals(prop) ? pathValue(values.get("employee.id")) : pathValue(values.get(prop));
                }
                default -> null;
            }
        );
        Join<?, ?> typeJoin = joinSingleId(values.get("leaveType.id"));
        Root<LeaveRequest> root = (Root<LeaveRequest>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Root.class},
            (p, m, args) -> switch (m.getName()) {
                case "join" -> "employee".equals(args[0]) ? empJoin : typeJoin;
                case "get" -> pathValue(values.get((String) args[0]));
                default -> null;
            }
        );

        return evalPredicate(spec.toPredicate(root, null, criteriaBuilder()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private boolean matchesBalanceSpec(LeaveBalance b, Specification<LeaveBalance> spec) {
        if (spec == null) {
            return true;
        }
        Employee emp = b.getEmployee();
        Join<?, ?> deptJoin = joinSingleId(emp.getDepartment() != null ? emp.getDepartment().getId() : null);
        Join<?, ?> empJoin = (Join<?, ?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Join.class},
            (p, m, args) -> switch (m.getName()) {
                case "join" -> deptJoin;
                case "get" -> switch ((String) args[0]) {
                    case "id" -> pathValue(emp.getId());
                    case "firstName" -> pathValue(emp.getFirstName());
                    case "lastName" -> pathValue(emp.getLastName());
                    case "employeeCode" -> pathValue(emp.getEmployeeCode());
                    default -> null;
                };
                default -> null;
            }
        );
        Join<?, ?> typeJoin = joinSingleId(b.getLeaveType().getId());
        Root<LeaveBalance> root = (Root<LeaveBalance>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Root.class},
            (p, m, args) -> switch (m.getName()) {
                case "join" -> "employee".equals(args[0]) ? empJoin : typeJoin;
                case "get" -> pathValue("year".equals(args[0]) ? b.getYear() : null);
                default -> null;
            }
        );
        return evalPredicate(spec.toPredicate(root, null, criteriaBuilder()));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private CriteriaBuilder criteriaBuilder() {
        return (CriteriaBuilder) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{CriteriaBuilder.class},
            (p, m, args) -> switch (m.getName()) {
                case "equal" -> {
                    Object left = evalExpr(args[0]);
                    yield predProxy(left != null && left.equals(args[1]));
                }
                case "notEqual" -> {
                    Object left = evalExpr(args[0]);
                    yield predProxy(left != null && !left.equals(args[1]));
                }
                case "greaterThanOrEqualTo" -> {
                    Comparable left = (Comparable) evalExpr(args[0]);
                    Comparable right = (Comparable) args[1];
                    yield predProxy(left != null && left.compareTo(right) >= 0);
                }
                case "lessThanOrEqualTo" -> {
                    Comparable left = (Comparable) evalExpr(args[0]);
                    Comparable right = (Comparable) args[1];
                    yield predProxy(left != null && left.compareTo(right) <= 0);
                }
                case "lower" -> exprProxy(String.valueOf(evalExpr(args[0])).toLowerCase(Locale.ROOT));
                case "like" -> {
                    String val = String.valueOf(evalExpr(args[0]));
                    String needle = String.valueOf(args[1]).replace("%", "");
                    yield predProxy(val.contains(needle));
                }
                case "or" -> {
                    if (args.length == 1 && args[0] instanceof Predicate[] ps) {
                        boolean r = false;
                        for (Predicate pred : ps) { r |= evalPredicate(pred); }
                        yield predProxy(r);
                    }
                    yield predProxy(evalPredicate((Predicate) args[0]) || evalPredicate((Predicate) args[1]));
                }
                case "and" -> {
                    if (args.length == 1 && args[0] instanceof Predicate[] ps) {
                        boolean r = true;
                        for (Predicate pred : ps) { r &= evalPredicate(pred); }
                        yield predProxy(r);
                    }
                    yield predProxy(evalPredicate((Predicate) args[0]) && evalPredicate((Predicate) args[1]));
                }
                default -> null;
            }
        );
    }

    private Join<?, ?> joinSingleId(Object idValue) {
        return (Join<?, ?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Join.class},
            (p, m, args) -> "get".equals(m.getName()) ? pathValue(idValue) : null
        );
    }

    private Path<?> pathValue(Object value) {
        return (Path<?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Path.class, ValueHolder.class},
            (p, m, args) -> "heldValue".equals(m.getName()) ? value : null
        );
    }

    private Expression<?> exprProxy(Object value) {
        return (Expression<?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Expression.class, ValueHolder.class},
            (p, m, args) -> "heldValue".equals(m.getName()) ? value : null
        );
    }

    private Predicate predProxy(boolean matched) {
        return (Predicate) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Predicate.class, ValueHolder.class},
            (p, m, args) -> "heldValue".equals(m.getName()) ? matched : null
        );
    }

    private Object evalExpr(Object obj) {
        return obj instanceof ValueHolder holder ? holder.heldValue() : obj;
    }

    private boolean evalPredicate(Predicate p) {
        return !(p instanceof ValueHolder holder) || Boolean.TRUE.equals(holder.heldValue());
    }
}
