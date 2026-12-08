package com.hrmspro.modules.attendance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.controller.AttendanceController;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.mapper.AttendanceMapper;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.repository.EmployeeReportProjection;
import com.hrmspro.modules.attendance.repository.StatusAggregateProjection;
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
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = {AttendanceController.class})
@ActiveProfiles("test")
@EnableConfigurationProperties({AttendanceProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    AttendanceService.class,
    AttendanceMapper.class,
    AttendanceModuleIntegrationTest.MutableClockConfig.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class AttendanceModuleIntegrationTest {

    @TestConfiguration
    static class MutableClockConfig {

        private static final AtomicReference<Instant> NOW = new AtomicReference<>(
            Instant.parse("2026-12-04T04:00:00Z")
        );

        static void setInstant(String isoInstant) {
            NOW.set(Instant.parse(isoInstant));
        }

        @Bean
        @Primary
        Clock testClock() {
            return new Clock() {
                @Override
                public ZoneId getZone() {
                    return ZoneId.of("UTC");
                }

                @Override
                public Clock withZone(ZoneId zone) {
                    return this;
                }

                @Override
                public Instant instant() {
                    return NOW.get();
                }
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
    private AttendanceRecordRepository attendanceRecordRepository;

    @MockBean
    private AttendancePolicyRepository attendancePolicyRepository;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> usersById = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employeesById = new ConcurrentHashMap<>();
    private final Map<UUID, AttendanceRecord> recordsById = new ConcurrentHashMap<>();
    private final Map<String, AttendancePolicy> policiesByKey = new ConcurrentHashMap<>();

    private User superAdminUser;
    private User hrAdminUser;
    private User managerUser;
    private User employeeUser;
    private User secondEmployeeUser;

    private Employee superAdminEmp;
    private Employee hrAdminEmp;
    private Employee managerEmp;
    private Employee employeeEmp;
    private Employee secondEmployeeEmp;

    private Department engDept;
    private Department finDept;

    @BeforeEach
    void setUp() {
        usersById.clear();
        employeesById.clear();
        recordsById.clear();
        policiesByKey.clear();

        MutableClockConfig.setInstant("2026-12-04T04:00:00Z"); // 09:30 Asia/Kolkata

        engDept = createDepartment("Engineering", "ENG");
        finDept = createDepartment("Finance", "FIN");

        superAdminUser = createUser("Riya", "Shah", "superadmin@test.local", Role.SUPER_ADMIN, "Engineering", "EMP-0001");
        hrAdminUser = createUser("Kabir", "Mehta", "hradmin@test.local", Role.HR_ADMIN, "Engineering", "EMP-0002");
        managerUser = createUser("Ananya", "Rao", "manager@test.local", Role.SENIOR_MANAGER, "Engineering", "EMP-0003");
        employeeUser = createUser("Dev", "Khanna", "employee@test.local", Role.EMPLOYEE, "Finance", "EMP-0004");
        secondEmployeeUser = createUser("Neha", "Verma", "employee2@test.local", Role.EMPLOYEE, "Engineering", "EMP-0005");

        superAdminEmp = createEmployee(superAdminUser, engDept, EmploymentStatus.ACTIVE);
        hrAdminEmp = createEmployee(hrAdminUser, engDept, EmploymentStatus.ACTIVE);
        managerEmp = createEmployee(managerUser, engDept, EmploymentStatus.ACTIVE);
        employeeEmp = createEmployee(employeeUser, finDept, EmploymentStatus.ACTIVE);
        secondEmployeeEmp = createEmployee(secondEmployeeUser, engDept, EmploymentStatus.ACTIVE);

        AttendancePolicy defaultPolicy = new AttendancePolicy();
        defaultPolicy.setId(UUID.randomUUID());
        defaultPolicy.setPolicyKey(AttendanceService.DEFAULT_POLICY_KEY);
        defaultPolicy.setTimezone("Asia/Kolkata");
        defaultPolicy.setWorkStartTime(LocalTime.of(9, 30));
        defaultPolicy.setWorkEndTime(LocalTime.of(18, 30));
        defaultPolicy.setGracePeriodMinutes(15);
        defaultPolicy.setMinFullDayMinutes(480);
        defaultPolicy.setMinHalfDayMinutes(240);
        defaultPolicy.setWeeklyOffDays(new LinkedHashSet<>(Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)));
        policiesByKey.put(AttendanceService.DEFAULT_POLICY_KEY, defaultPolicy);

        when(attendancePolicyRepository.findByPolicyKey(anyString())).thenAnswer(inv ->
            Optional.ofNullable(policiesByKey.get(inv.getArgument(0, String.class)))
        );
        when(attendancePolicyRepository.save(any(AttendancePolicy.class))).thenAnswer(inv -> {
            AttendancePolicy policy = inv.getArgument(0, AttendancePolicy.class);
            if (policy.getId() == null) {
                policy.setId(UUID.randomUUID());
            }
            policiesByKey.put(policy.getPolicyKey(), policy);
            return policy;
        });

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        });

        when(employeeRepository.findWithDetailsByUser_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0, UUID.class);
            return employeesById.values().stream().filter(e -> e.getUser().getId().equals(uid)).findFirst();
        });
        when(employeeRepository.existsById(any(UUID.class))).thenAnswer(inv ->
            employeesById.containsKey(inv.getArgument(0, UUID.class))
        );

        when(attendanceRecordRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(recordsById.get(inv.getArgument(0, UUID.class)))
        );
        when(attendanceRecordRepository.findByEmployee_IdAndAttendanceDate(any(UUID.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                UUID empId = inv.getArgument(0, UUID.class);
                LocalDate date = inv.getArgument(1, LocalDate.class);
                return recordsById.values().stream()
                    .filter(r -> r.getEmployee().getId().equals(empId) && r.getAttendanceDate().equals(date))
                    .findFirst();
            });
        when(attendanceRecordRepository.save(any(AttendanceRecord.class))).thenAnswer(inv -> {
            AttendanceRecord r = inv.getArgument(0, AttendanceRecord.class);
            OffsetDateTime now = OffsetDateTime.now();
            if (r.getId() == null) {
                r.setId(UUID.randomUUID());
            }
            try {
                var createdField = AttendanceRecord.class.getDeclaredField("createdAt");
                createdField.setAccessible(true);
                if (createdField.get(r) == null) {
                    createdField.set(r, now);
                }
                var updatedField = AttendanceRecord.class.getDeclaredField("updatedAt");
                updatedField.setAccessible(true);
                updatedField.set(r, now);
            } catch (ReflectiveOperationException ignored) {
            }
            recordsById.put(r.getId(), r);
            return r;
        });

        when(attendanceRecordRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Specification<AttendanceRecord> spec = inv.getArgument(0, Specification.class);
            Pageable pageable = inv.getArgument(1, Pageable.class);
            List<AttendanceRecord> filtered = recordsById.values().stream()
                .filter(record -> matchesSpec(record, spec))
                .sorted(buildRecordComparator(pageable.getSort()))
                .toList();

            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), filtered.size());
            List<AttendanceRecord> slice = start >= filtered.size() ? List.of() : filtered.subList(start, end);
            return new PageImpl<>(slice, pageable, filtered.size());
        });

        when(attendanceRecordRepository.aggregateStatusSummary(any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> aggregateStatus(recordsById.values(), inv.getArgument(0), inv.getArgument(1)));
        when(attendanceRecordRepository.aggregateStatusSummaryByEmployee(
            any(UUID.class), any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                UUID empId = inv.getArgument(0);
                List<AttendanceRecord> list = recordsById.values().stream()
                    .filter(r -> r.getEmployee().getId().equals(empId))
                    .toList();
                return aggregateStatus(list, inv.getArgument(1), inv.getArgument(2));
            });
        when(attendanceRecordRepository.aggregateStatusSummaryByDepartment(
            any(UUID.class), any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> {
                UUID deptId = inv.getArgument(0);
                List<AttendanceRecord> list = recordsById.values().stream()
                    .filter(r -> r.getEmployee().getDepartment() != null
                        && r.getEmployee().getDepartment().getId().equals(deptId))
                    .toList();
                return aggregateStatus(list, inv.getArgument(1), inv.getArgument(2));
            });
        when(attendanceRecordRepository.aggregateEmployeeReport(any(LocalDate.class), any(LocalDate.class)))
            .thenAnswer(inv -> aggregateReports(inv.getArgument(0), inv.getArgument(1)));
    }

    @Test
    void checkInAndDuplicateCheckInAndTimezoneBoundaryBehavior() throws Exception {
        String empToken = jwtService.generateAccessToken(employeeUser);

        // 09:38 IST (04:08Z) -> within 15m grace -> PRESENT
        MutableClockConfig.setInstant("2026-12-04T04:08:00Z");

        mockMvc.perform(post("/api/v1/attendance/check-in")
                .header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"remarks\":\"Morning desk check-in\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employeeCode").value("EMP-0004"))
            .andExpect(jsonPath("$.attendanceDate").value("2026-12-04"))
            .andExpect(jsonPath("$.status").value("PRESENT"))
            .andExpect(jsonPath("$.lateMinutes").value(0));

        // Duplicate check-in same day -> 409 Conflict
        mockMvc.perform(post("/api/v1/attendance/check-in")
                .header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict());

        // Timezone midnight boundary: 2026-12-04T19:00:00Z = 2026-12-05 00:30:00 Asia/Kolkata
        // Second employee checks in across UTC date boundary -> attendanceDate must be 2026-12-05 (IST)
        String emp2Token = jwtService.generateAccessToken(secondEmployeeUser);
        MutableClockConfig.setInstant("2026-12-04T19:00:00Z");

        mockMvc.perform(post("/api/v1/attendance/check-in")
                .header("Authorization", "Bearer " + emp2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.attendanceDate").value("2026-12-05"))
            .andExpect(jsonPath("$.status").value("PRESENT"));
    }

    @Test
    void checkOutRulesDurationLateEarlyAndStatusCalculation() throws Exception {
        String empToken = jwtService.generateAccessToken(employeeUser);
        String secondToken = jwtService.generateAccessToken(secondEmployeeUser);

        // 1) Check-out without check-in -> 409 Conflict
        mockMvc.perform(post("/api/v1/attendance/check-out")
                .header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict());

        // 2) Late arrival + full working day: 10:00 IST (04:30Z) -> 18:30 IST (13:00Z) => 510 mins (>=480), late=30 => LATE
        MutableClockConfig.setInstant("2026-12-04T04:30:00Z");
        mockMvc.perform(post("/api/v1/attendance/check-in")
                .header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("LATE"))
            .andExpect(jsonPath("$.lateMinutes").value(30));

        // Invalid check-out earlier than check-in -> 400 Bad Request
        MutableClockConfig.setInstant("2026-12-04T04:15:00Z");
        mockMvc.perform(post("/api/v1/attendance/check-out")
                .header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());

        MutableClockConfig.setInstant("2026-12-04T13:00:00Z"); // 18:30 IST
        mockMvc.perform(post("/api/v1/attendance/check-out")
                .header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"remarks\":\"Completed shift\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalWorkingMinutes").value(510))
            .andExpect(jsonPath("$.earlyDepartureMinutes").value(0))
            .andExpect(jsonPath("$.status").value("LATE"));

        // Duplicate check-out -> 409 Conflict
        mockMvc.perform(post("/api/v1/attendance/check-out")
                .header("Authorization", "Bearer " + empToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict());

        // 3) Early departure half-day: 09:30 IST (04:00Z) -> 14:30 IST (09:00Z) => 300 mins (>=240, <480), early=240 => HALF_DAY
        MutableClockConfig.setInstant("2026-12-04T04:00:00Z");
        mockMvc.perform(post("/api/v1/attendance/check-in")
                .header("Authorization", "Bearer " + secondToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PRESENT"));

        MutableClockConfig.setInstant("2026-12-04T09:00:00Z"); // 14:30 IST -> 4h before 18:30 IST
        mockMvc.perform(post("/api/v1/attendance/check-out")
                .header("Authorization", "Bearer " + secondToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalWorkingMinutes").value(300))
            .andExpect(jsonPath("$.earlyDepartureMinutes").value(240))
            .andExpect(jsonPath("$.status").value("HALF_DAY"));
    }

    @Test
    void historyDateRangeFilteringPaginationAndAuthorizationBoundaries() throws Exception {
        seedHistoryData();

        String empToken = jwtService.generateAccessToken(employeeUser);
        String mgrToken = jwtService.generateAccessToken(managerUser);
        String hrToken = jwtService.generateAccessToken(hrAdminUser);

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/v1/attendance/my"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/attendance"))
            .andExpect(status().isUnauthorized());

        // Employee own attendance history + pagination + date filter
        mockMvc.perform(get("/api/v1/attendance/my?startDate=2026-12-01&endDate=2026-12-04&page=0&size=2")
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(2)))
            .andExpect(jsonPath("$.totalElements").value(4))
            .andExpect(jsonPath("$.totalPages").value(2));

        // Invalid date range -> 400
        mockMvc.perform(get("/api/v1/attendance/my?startDate=2026-12-10&endDate=2026-12-01")
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isBadRequest());

        // Employee forbidden from viewing directory, reports, or another employee's attendance/summary
        mockMvc.perform(get("/api/v1/attendance").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/attendance/reports").header("Authorization", "Bearer " + empToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/attendance/employee/" + secondEmployeeEmp.getId())
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/attendance/summary?employeeId=" + secondEmployeeEmp.getId())
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isForbidden());

        // Find one of secondEmployeeEmp's records and verify employeeUser gets 403 by ID
        UUID secondRecordId = recordsById.values().stream()
            .filter(r -> r.getEmployee().getId().equals(secondEmployeeEmp.getId()))
            .findFirst()
            .orElseThrow()
            .getId();
        mockMvc.perform(get("/api/v1/attendance/" + secondRecordId).header("Authorization", "Bearer " + empToken))
            .andExpect(status().isForbidden());

        // Manager read access (can read directory + employee history, cannot correct)
        mockMvc.perform(get("/api/v1/attendance?departmentId=" + finDept.getId() + "&status=LATE")
                .header("Authorization", "Bearer " + mgrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andExpect(jsonPath("$.items[0].employeeCode").value("EMP-0004"));

        // SENIOR_MANAGER & EMPLOYEE cannot call PUT correction or PUT policy even with empty payload -> 403
        mockMvc.perform(put("/api/v1/attendance/" + secondRecordId)
                .header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/attendance/policy")
                .header("Authorization", "Bearer " + mgrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());

        // HR admin full listing
        mockMvc.perform(get("/api/v1/attendance?page=0&size=3")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(3)))
            .andExpect(jsonPath("$.totalElements").value(6));
    }

    @Test
    void administrativeCorrectionValidationAndAuditTrail() throws Exception {
        AttendanceRecord target = saveRecord(
            employeeEmp,
            LocalDate.of(2026, 12, 3),
            AttendanceStatus.ABSENT,
            null,
            null,
            null,
            0,
            0,
            "Missed punch"
        );

        String hrToken = jwtService.generateAccessToken(hrAdminUser);

        // Missing correction reason -> 400
        String missingReason = """
            {
              "checkInTime": "2026-12-03T09:28:00+05:30",
              "checkOutTime": "2026-12-03T18:35:00+05:30",
              "status": "PRESENT",
              "reason": "  "
            }
            """;
        mockMvc.perform(put("/api/v1/attendance/" + target.getId())
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(missingReason))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.reason").exists());

        // Check-out earlier than check-in -> 400
        String badOrder = """
            {
              "checkInTime": "2026-12-03T18:00:00+05:30",
              "checkOutTime": "2026-12-03T09:00:00+05:30",
              "status": "PRESENT",
              "reason": "Biometric punch regularized"
            }
            """;
        mockMvc.perform(put("/api/v1/attendance/" + target.getId())
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(badOrder))
            .andExpect(status().isBadRequest());

        // Valid HR correction -> 200, updates duration, status, audit trail
        String validCorrection = """
            {
              "checkInTime": "2026-12-03T09:25:00+05:30",
              "checkOutTime": "2026-12-03T18:35:00+05:30",
              "status": "PRESENT",
              "reason": "Biometric device offline; verified with manager.",
              "remarks": "Regularized by HR"
            }
            """;
        MvcResult result = mockMvc.perform(put("/api/v1/attendance/" + target.getId())
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validCorrection))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("PRESENT"))
            .andExpect(jsonPath("$.totalWorkingMinutes").value(550))
            .andExpect(jsonPath("$.lateMinutes").value(0))
            .andExpect(jsonPath("$.earlyDepartureMinutes").value(0))
            .andExpect(jsonPath("$.manuallyCorrected").value(true))
            .andExpect(jsonPath("$.correctionReason").value("Biometric device offline; verified with manager."))
            .andExpect(jsonPath("$.correctedByUserId").value(hrAdminUser.getId().toString()))
            .andExpect(jsonPath("$.correctedByName").value("Kabir Mehta"))
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(json.get("correctedAt").asText()).isNotBlank();
    }

    @Test
    void summaryAndReportAggregationCalculationsAndPolicyUpdate() throws Exception {
        seedHistoryData();

        String empToken = jwtService.generateAccessToken(employeeUser);
        String hrToken = jwtService.generateAccessToken(hrAdminUser);

        // Employee self summary (1 PRESENT, 1 LATE, 1 HALF_DAY, 1 ON_LEAVE -> countable = 3, effective = 2.5 => 83.33%)
        mockMvc.perform(get("/api/v1/attendance/summary?startDate=2026-12-01&endDate=2026-12-04")
                .header("Authorization", "Bearer " + empToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalRecords").value(4))
            .andExpect(jsonPath("$.presentCount").value(1))
            .andExpect(jsonPath("$.lateCount").value(1))
            .andExpect(jsonPath("$.halfDayCount").value(1))
            .andExpect(jsonPath("$.onLeaveCount").value(1))
            .andExpect(jsonPath("$.attendancePercentage").value(83.33));

        // Org report (4 for EMP-0004 + 2 for EMP-0005: 1 PRESENT + 1 ABSENT)
        mockMvc.perform(get("/api/v1/attendance/reports?startDate=2026-12-01&endDate=2026-12-04")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.summary.totalRecords").value(6))
            .andExpect(jsonPath("$.summary.presentCount").value(2))
            .andExpect(jsonPath("$.summary.absentCount").value(1))
            .andExpect(jsonPath("$.summary.onLeaveCount").value(1))
            .andExpect(jsonPath("$.employees.items", hasSize(2)));

        // Policy update by HR_ADMIN
        String updatePolicy = """
            {
              "timezone": "Asia/Kolkata",
              "workStartTime": "10:00:00",
              "workEndTime": "19:00:00",
              "gracePeriodMinutes": 10,
              "minFullDayMinutes": 480,
              "minHalfDayMinutes": 240,
              "weeklyOffDays": ["SATURDAY", "SUNDAY"]
            }
            """;
        mockMvc.perform(put("/api/v1/attendance/policy")
                .header("Authorization", "Bearer " + hrToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updatePolicy))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.workStartTime").value("10:00:00"))
            .andExpect(jsonPath("$.gracePeriodMinutes").value(10));
    }

    private void seedHistoryData() {
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        OffsetDateTime d1In = ZonedDateTime.of(2026, 12, 1, 9, 25, 0, 0, ist).toOffsetDateTime();
        OffsetDateTime d1Out = ZonedDateTime.of(2026, 12, 1, 18, 35, 0, 0, ist).toOffsetDateTime();
        saveRecord(employeeEmp, LocalDate.of(2026, 12, 1), AttendanceStatus.PRESENT, d1In, d1Out, 550, 0, 0, "Normal");

        OffsetDateTime d2In = ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, ist).toOffsetDateTime();
        OffsetDateTime d2Out = ZonedDateTime.of(2026, 12, 2, 18, 45, 0, 0, ist).toOffsetDateTime();
        saveRecord(employeeEmp, LocalDate.of(2026, 12, 2), AttendanceStatus.LATE, d2In, d2Out, 525, 30, 0, "Late");

        OffsetDateTime d3In = ZonedDateTime.of(2026, 12, 3, 9, 30, 0, 0, ist).toOffsetDateTime();
        OffsetDateTime d3Out = ZonedDateTime.of(2026, 12, 3, 14, 0, 0, 0, ist).toOffsetDateTime();
        saveRecord(employeeEmp, LocalDate.of(2026, 12, 3), AttendanceStatus.HALF_DAY, d3In, d3Out, 270, 0, 270, "Half");

        saveRecord(employeeEmp, LocalDate.of(2026, 12, 4), AttendanceStatus.ON_LEAVE, null, null, null, 0, 0, "Approved leave");

        saveRecord(secondEmployeeEmp, LocalDate.of(2026, 12, 1), AttendanceStatus.PRESENT, d1In, d1Out, 550, 0, 0, "Normal");
        saveRecord(secondEmployeeEmp, LocalDate.of(2026, 12, 2), AttendanceStatus.ABSENT, null, null, null, 0, 0, "Absent");
    }

    private AttendanceRecord saveRecord(
        Employee emp,
        LocalDate date,
        AttendanceStatus status,
        OffsetDateTime in,
        OffsetDateTime out,
        Integer mins,
        int late,
        int early,
        String remarks
    ) {
        AttendanceRecord record = new AttendanceRecord();
        record.setId(UUID.randomUUID());
        record.setEmployee(emp);
        record.setAttendanceDate(date);
        record.setStatus(status);
        record.setCheckInTime(in);
        record.setCheckOutTime(out);
        record.setTotalWorkingMinutes(mins);
        record.setLateMinutes(late);
        record.setEarlyDepartureMinutes(early);
        record.setRemarks(remarks);
        return attendanceRecordRepository.save(record);
    }

    private Department createDepartment(String name, String code) {
        Department d = new Department();
        d.setId(UUID.randomUUID());
        d.setDepartmentName(name);
        d.setDepartmentCode(code);
        d.setStatus(DepartmentStatus.ACTIVE);
        return d;
    }

    private User createUser(String first, String last, String email, Role role, String deptName, String code) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setFirstName(first);
        u.setLastName(last);
        u.setEmail(email);
        u.setPhone("+91 90000 00000");
        u.setRole(role);
        u.setDepartment(deptName);
        u.setDesignation("Staff");
        u.setEmployeeId(code);
        u.setStatus(AccountStatus.ACTIVE);
        u.setPasswordHash("hashed");
        usersById.put(u.getId(), u);
        return u;
    }

    private Employee createEmployee(User u, Department d, EmploymentStatus status) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setUser(u);
        e.setEmployeeCode(u.getEmployeeId());
        e.setFirstName(u.getFirstName());
        e.setLastName(u.getLastName());
        e.setEmail(u.getEmail());
        e.setPhoneNumber(u.getPhone());
        e.setDepartment(d);
        e.setDesignation("Engineer");
        e.setEmploymentType(EmploymentType.FULL_TIME);
        e.setDateOfJoining(LocalDate.of(2025, 1, 1));
        e.setEmploymentStatus(status);
        employeesById.put(e.getId(), e);
        return e;
    }

    private List<StatusAggregateProjection> aggregateStatus(
        Iterable<AttendanceRecord> source,
        LocalDate startDate,
        LocalDate endDate
    ) {
        Map<AttendanceStatus, Long> counts = new EnumMap<>(AttendanceStatus.class);
        Map<AttendanceStatus, Long> minutes = new EnumMap<>(AttendanceStatus.class);
        for (AttendanceRecord r : source) {
            if (!r.getAttendanceDate().isBefore(startDate) && !r.getAttendanceDate().isAfter(endDate)) {
                counts.merge(r.getStatus(), 1L, Long::sum);
                long m = r.getTotalWorkingMinutes() != null ? r.getTotalWorkingMinutes() : 0L;
                minutes.merge(r.getStatus(), m, Long::sum);
            }
        }
        List<StatusAggregateProjection> list = new ArrayList<>();
        for (AttendanceStatus s : counts.keySet()) {
            long c = counts.get(s);
            long m = minutes.getOrDefault(s, 0L);
            list.add(new StatusAggregateProjection() {
                @Override
                public AttendanceStatus getStatus() {
                    return s;
                }

                @Override
                public Long getCount() {
                    return c;
                }

                @Override
                public Long getTotalMinutes() {
                    return m;
                }
            });
        }
        return list;
    }

    private List<EmployeeReportProjection> aggregateReports(LocalDate startDate, LocalDate endDate) {
        Map<UUID, List<AttendanceRecord>> grouped = new LinkedHashMap<>();
        for (AttendanceRecord r : recordsById.values()) {
            if (!r.getAttendanceDate().isBefore(startDate) && !r.getAttendanceDate().isAfter(endDate)) {
                grouped.computeIfAbsent(r.getEmployee().getId(), ignored -> new ArrayList<>()).add(r);
            }
        }
        List<EmployeeReportProjection> projections = new ArrayList<>();
        for (List<AttendanceRecord> empRecords : grouped.values()) {
            Employee emp = empRecords.getFirst().getEmployee();
            Department dept = emp.getDepartment();
            long present = empRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
            long late = empRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
            long halfDay = empRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.HALF_DAY).count();
            long absent = empRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
            long onLeave = empRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.ON_LEAVE).count();
            long holiday = empRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.HOLIDAY).count();
            long weeklyOff = empRecords.stream().filter(r -> r.getStatus() == AttendanceStatus.WEEKLY_OFF).count();
            long mins = empRecords.stream()
                .mapToLong(r -> r.getTotalWorkingMinutes() != null ? r.getTotalWorkingMinutes() : 0L)
                .sum();
            long total = empRecords.size();

            projections.add(new EmployeeReportProjection() {
                @Override public UUID getEmployeeId() { return emp.getId(); }
                @Override public String getEmployeeCode() { return emp.getEmployeeCode(); }
                @Override public String getFirstName() { return emp.getFirstName(); }
                @Override public String getLastName() { return emp.getLastName(); }
                @Override public UUID getDepartmentId() { return dept != null ? dept.getId() : null; }
                @Override public String getDepartmentName() { return dept != null ? dept.getDepartmentName() : null; }
                @Override public Long getTotalRecords() { return total; }
                @Override public Long getPresentCount() { return present; }
                @Override public Long getLateCount() { return late; }
                @Override public Long getHalfDayCount() { return halfDay; }
                @Override public Long getAbsentCount() { return absent; }
                @Override public Long getOnLeaveCount() { return onLeave; }
                @Override public Long getHolidayCount() { return holiday; }
                @Override public Long getWeeklyOffCount() { return weeklyOff; }
                @Override public Long getTotalWorkingMinutes() { return mins; }
            });
        }
        return projections;
    }

    private Comparator<AttendanceRecord> buildRecordComparator(Sort sort) {
        Sort.Order order = sort.stream().findFirst().orElse(Sort.Order.desc("attendanceDate"));
        Comparator<AttendanceRecord> cmp = switch (order.getProperty()) {
            case "employee.firstName" -> Comparator.comparing(r -> r.getEmployee().getFirstName(), String.CASE_INSENSITIVE_ORDER);
            case "status" -> Comparator.comparing(r -> r.getStatus().name());
            default -> Comparator.comparing(AttendanceRecord::getAttendanceDate);
        };
        return order.isDescending() ? cmp.reversed() : cmp;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private boolean matchesSpec(AttendanceRecord record, Specification<AttendanceRecord> spec) {
        if (spec == null) {
            return true;
        }
        Map<String, Object> fieldValues = new LinkedHashMap<>();
        fieldValues.put("employee.id", record.getEmployee().getId());
        fieldValues.put("department.id", record.getEmployee().getDepartment() != null ? record.getEmployee().getDepartment().getId() : null);
        fieldValues.put("status", record.getStatus());
        fieldValues.put("attendanceDate", record.getAttendanceDate());
        fieldValues.put("firstName", record.getEmployee().getFirstName());
        fieldValues.put("lastName", record.getEmployee().getLastName());
        fieldValues.put("employeeCode", record.getEmployee().getEmployeeCode());

        Join<?, ?> deptJoin = (Join<?, ?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Join.class},
            (p, m, args) -> "get".equals(m.getName()) ? pathProxy("department.id", fieldValues) : null
        );
        Join<?, ?> empJoin = (Join<?, ?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Join.class},
            (p, m, args) -> switch (m.getName()) {
                case "join" -> deptJoin;
                case "get" -> {
                    String prop = (String) args[0];
                    yield "id".equals(prop) ? pathProxy("employee.id", fieldValues) : pathProxy(prop, fieldValues);
                }
                default -> null;
            }
        );
        Root<AttendanceRecord> root = (Root<AttendanceRecord>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Root.class},
            (p, m, args) -> switch (m.getName()) {
                case "join" -> empJoin;
                case "get" -> pathProxy((String) args[0], fieldValues);
                default -> null;
            }
        );
        CriteriaBuilder cb = (CriteriaBuilder) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{CriteriaBuilder.class},
            (p, m, args) -> switch (m.getName()) {
                case "equal" -> {
                    Object left = evalExpr(args[0]);
                    Object right = args[1];
                    yield predicateProxy(left != null && left.equals(right));
                }
                case "greaterThanOrEqualTo" -> {
                    Comparable left = (Comparable) evalExpr(args[0]);
                    Comparable right = (Comparable) args[1];
                    yield predicateProxy(left != null && left.compareTo(right) >= 0);
                }
                case "lessThanOrEqualTo" -> {
                    Comparable left = (Comparable) evalExpr(args[0]);
                    Comparable right = (Comparable) args[1];
                    yield predicateProxy(left != null && left.compareTo(right) <= 0);
                }
                case "lower" -> exprProxy(String.valueOf(evalExpr(args[0])).toLowerCase(Locale.ROOT));
                case "like" -> {
                    String value = String.valueOf(evalExpr(args[0]));
                    String needle = String.valueOf(args[1]).replace("%", "");
                    yield predicateProxy(value.contains(needle));
                }
                case "or" -> {
                    Predicate[] arr = args[0] instanceof Predicate[] ps ? ps : new Predicate[0];
                    boolean res = false;
                    for (Predicate pred : arr) {
                        res |= evalPred(pred);
                    }
                    yield predicateProxy(res);
                }
                case "and" -> {
                    Predicate[] arr = args[0] instanceof Predicate[] ps ? ps : new Predicate[0];
                    boolean res = true;
                    for (Predicate pred : arr) {
                        res &= evalPred(pred);
                    }
                    yield predicateProxy(res);
                }
                default -> null;
            }
        );

        Predicate pred = spec.toPredicate(root, null, cb);
        return evalPred(pred);
    }

    private interface ValueHolder {
        Object heldValue();
    }

    private Path<?> pathProxy(String key, Map<String, Object> values) {
        Object val = values.get(key);
        return (Path<?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Path.class, ValueHolder.class},
            (p, m, args) -> "heldValue".equals(m.getName()) ? val : null
        );
    }

    private Expression<?> exprProxy(Object value) {
        return (Expression<?>) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Expression.class, ValueHolder.class},
            (p, m, args) -> "heldValue".equals(m.getName()) ? value : null
        );
    }

    private Predicate predicateProxy(boolean matched) {
        return (Predicate) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[]{Predicate.class, ValueHolder.class},
            (p, m, args) -> "heldValue".equals(m.getName()) ? matched : null
        );
    }

    private Object evalExpr(Object proxyOrVal) {
        if (proxyOrVal instanceof ValueHolder holder) {
            return holder.heldValue();
        }
        return proxyOrVal;
    }

    private boolean evalPred(Predicate p) {
        return !(p instanceof ValueHolder holder) || Boolean.TRUE.equals(holder.heldValue());
    }
}
