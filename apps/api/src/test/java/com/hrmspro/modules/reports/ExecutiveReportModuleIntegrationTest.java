package com.hrmspro.modules.reports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hrmspro.modules.attendance.config.AttendanceClockConfig;
import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentRequestRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.helpdesk.config.HelpdeskProperties;
import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.TicketCategory;
import com.hrmspro.modules.helpdesk.domain.TicketFeedback;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.helpdesk.repository.SupportGroupRepository;
import com.hrmspro.modules.helpdesk.repository.TicketFeedbackRepository;
import com.hrmspro.modules.helpdesk.service.HelpdeskAccessService;
import com.hrmspro.modules.leave.domain.LeaveBalance;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.repository.LeaveBalanceRepository;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.payroll.domain.PayrollRecord;
import com.hrmspro.modules.payroll.domain.PayrollRun;
import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.domain.ProrationBasis;
import com.hrmspro.modules.payroll.repository.PayrollRecordRepository;
import com.hrmspro.modules.payroll.repository.PayrollRunRepository;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.CandidateSource;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOffer;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.reports.controller.ExecutiveReportController;
import com.hrmspro.modules.reports.service.ExecutiveCoreHrReportService;
import com.hrmspro.modules.reports.service.ExecutiveOperationsReportService;
import com.hrmspro.modules.reports.service.ExecutiveReportExportService;
import com.hrmspro.modules.reports.service.ExecutiveReportScopeService;
import com.hrmspro.modules.reports.service.ExecutiveReportService;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(controllers = ExecutiveReportController.class)
@ActiveProfiles("test")
@EnableConfigurationProperties({AttendanceProperties.class, HelpdeskProperties.class})
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    AttendanceClockConfig.class,
    HelpdeskAccessService.class,
    ExecutiveReportScopeService.class,
    ExecutiveCoreHrReportService.class,
    ExecutiveOperationsReportService.class,
    ExecutiveReportService.class,
    ExecutiveReportExportService.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class ExecutiveReportModuleIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockBean private EmployeeRepository employeeRepository;
    @MockBean private DepartmentRepository departmentRepository;
    @MockBean private AttendanceRecordRepository attendanceRepository;
    @MockBean private LeaveRequestRepository leaveRequestRepository;
    @MockBean private LeaveBalanceRepository leaveBalanceRepository;
    @MockBean private PayrollRunRepository payrollRunRepository;
    @MockBean private PayrollRecordRepository payrollRecordRepository;
    @MockBean private PayslipRepository payslipRepository;
    @MockBean private JobOpeningRepository jobOpeningRepository;
    @MockBean private JobApplicationRepository jobApplicationRepository;
    @MockBean private JobOfferRepository jobOfferRepository;
    @MockBean private DocumentRepository documentRepository;
    @MockBean private DocumentCategoryRepository documentCategoryRepository;
    @MockBean private DocumentRequestRepository documentRequestRepository;
    @MockBean private HelpdeskTicketRepository ticketRepository;
    @MockBean private TicketFeedbackRepository feedbackRepository;
    @MockBean private SupportGroupRepository supportGroupRepository;
    @MockBean private UserRepository userRepository;
    @MockBean private RefreshTokenRepository refreshTokenRepository;
    @MockBean private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> users = new ConcurrentHashMap<>();
    private final Map<UUID, Department> departments = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employees = new ConcurrentHashMap<>();

    private User superAdmin;
    private User hrAdmin;
    private User managerUser;
    private User emp1User;
    private User emp2User;

    private Department engDept;
    private Department finDept;
    private Employee managerEmp;
    private Employee emp1;
    private Employee emp2;
    private Employee exitedEmp;

    private String superToken;
    private String hrToken;
    private String managerToken;
    private String emp1Token;

    @BeforeEach
    void setUp() {
        users.clear();
        departments.clear();
        employees.clear();

        superAdmin = makeUser("admin@hrmspro.com", Role.SUPER_ADMIN, "Riya", "Admin", "Executive");
        hrAdmin = makeUser("hr@hrmspro.com", Role.HR_ADMIN, "Kabir", "Mehta", "People Operations");
        managerUser = makeUser("mgr@hrmspro.com", Role.SENIOR_MANAGER, "Ananya", "Rao", "Engineering");
        emp1User = makeUser("emp1@hrmspro.com", Role.EMPLOYEE, "Dev", "Khanna", "Engineering");
        emp2User = makeUser("emp2@hrmspro.com", Role.EMPLOYEE, "Neha", "Verma", "Finance");
        User exitedUser = makeUser("exit@hrmspro.com", Role.EMPLOYEE, "Sam", "Old", "Engineering");

        engDept = makeDept("ENG", "Engineering", managerUser);
        finDept = makeDept("FIN", "=FinanceFormulaDept", null);

        managerEmp = makeEmp("EMP-0003", managerUser, engDept, null, EmploymentStatus.ACTIVE, LocalDate.of(2024, 1, 10), null);
        emp1 = makeEmp("EMP-0004", emp1User, engDept, managerEmp, EmploymentStatus.ACTIVE, LocalDate.of(2026, 4, 5), null);
        emp2 = makeEmp("EMP-0005", emp2User, finDept, null, EmploymentStatus.ACTIVE, LocalDate.of(2025, 6, 1), null);
        exitedEmp = makeEmp("EMP-0006", exitedUser, engDept, managerEmp, EmploymentStatus.TERMINATED, LocalDate.of(2025, 1, 1), LocalDate.of(2026, 4, 20));

        superToken = jwtService.generateAccessToken(superAdmin);
        hrToken = jwtService.generateAccessToken(hrAdmin);
        managerToken = jwtService.generateAccessToken(managerUser);
        emp1Token = jwtService.generateAccessToken(emp1User);

        wireData();
    }

    @Test
    void enforcesRoleSecurityAccurateMetricsExportsAndEmptyDatasets() throws Exception {
        // 1. Unauthenticated access denied
        mockMvc.perform(get("/api/v1/reports/overview")).andExpect(status().isUnauthorized());

        // 2. Role access metadata & strict endpoint authorization
        mockMvc.perform(get("/api/v1/reports/access").header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scopeMode").value("ORGANIZATION"));

        mockMvc.perform(get("/api/v1/reports/access").header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scopeMode").value("REPORTING_TEAM"))
            .andExpect(jsonPath("$.allowedReports", not(hasItem("PAYROLL"))))
            .andExpect(jsonPath("$.allowedReports", not(hasItem("RECRUITMENT"))))
            .andExpect(jsonPath("$.allowedReports", not(hasItem("DOCUMENTS"))));

        // Senior Manager blocked from Payroll, Recruitment, Documents, foreign department, foreign employee, & restricted CSV/PDF exports
        mockMvc.perform(get("/api/v1/reports/payroll").header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/recruitment").header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/documents").header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/export/csv?reportType=PAYROLL").header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/attendance?departmentId=" + finDept.getId()).header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/attendance?employeeId=" + emp2.getId()).header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isForbidden());

        // Employee blocked from Workforce, Departments, Recruitment & foreign employee filter
        mockMvc.perform(get("/api/v1/reports/workforce").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/departments").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/recruitment").header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/reports/attendance?employeeId=" + emp2.getId()).header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isForbidden());

        // 3. Super Admin Overview & Workforce / Attendance / Leave / Payroll / Recruitment / Documents / Helpdesk accuracy
        mockMvc.perform(get("/api/v1/reports/workforce?startDate=2026-04-01&endDate=2026-04-30&granularity=MONTHLY")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalHeadcount").value(4))
            .andExpect(jsonPath("$.activeCount").value(3))
            .andExpect(jsonPath("$.joinedInPeriod").value(1))
            .andExpect(jsonPath("$.exitedInPeriod").value(1))
            .andExpect(jsonPath("$.attritionRatePercentage").value(33.33));

        // Senior Manager team-scoped workforce excludes Finance emp2
        mockMvc.perform(get("/api/v1/reports/workforce?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.scopeMode").value("REPORTING_TEAM"))
            .andExpect(jsonPath("$.totalHeadcount").value(2));

        // Attendance: 1 PRESENT (480m), 1 HALF_DAY (240m), 1 ABSENT (0m), 1 ON_LEAVE (ignored from countable) => (1 + 0.5)/3 = 50.0%, 12.0h total
        mockMvc.perform(get("/api/v1/reports/attendance?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.countableDays").value(3))
            .andExpect(jsonPath("$.attendanceRatePercentage").value(50.0))
            .andExpect(jsonPath("$.totalWorkingHours").value(12.0));

        // Leave: 1 APPROVED (5d), 1 REJECTED (2d) => 50% approval, balance allocated=20, used=5 => 25.0% utilization
        mockMvc.perform(get("/api/v1/reports/leave?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalApprovedDays").value(5.0))
            .andExpect(jsonPath("$.approvalRatePercentage").value(50.0))
            .andExpect(jsonPath("$.overallUtilizationPercentage").value(25.0));

        // Org Payroll (HR_ADMIN) vs Personal Payroll (EMPLOYEE)
        mockMvc.perform(get("/api/v1/reports/payroll?startDate=2026-04-01&endDate=2026-04-30&granularity=YEARLY")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.personalPayslipsOnly").value(false))
            .andExpect(jsonPath("$.totalGrossEarnings").value(220000.00))
            .andExpect(jsonPath("$.totalNetPay").value(195000.00))
            .andExpect(jsonPath("$.periodTrend[0].period").value("2026"));

        mockMvc.perform(get("/api/v1/reports/payroll?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.personalPayslipsOnly").value(true))
            .andExpect(jsonPath("$.totalNetPay").value(90000.00));

        // Recruitment & Documents (Super Admin / HR Admin)
        mockMvc.perform(get("/api/v1/reports/recruitment?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.vacancyFulfillmentPercentage").value(50.0))
            .andExpect(jsonPath("$.offerAcceptancePercentage").value(100.0))
            .andExpect(jsonPath("$.averageTimeToHireDays").value(10.0));

        mockMvc.perform(get("/api/v1/reports/documents")
                .header("Authorization", "Bearer " + hrToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verifiedCount").value(1))
            .andExpect(jsonPath("$.completenessPercentage").value(33.33));

        // Employee Documents returns personal-only compliance
        mockMvc.perform(get("/api/v1/reports/documents")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.personalDocumentsOnly").value(true))
            .andExpect(jsonPath("$.verifiedCount").value(1))
            .andExpect(jsonPath("$.completenessPercentage").value(100.0));

        // Helpdesk confidential exclusion: non-support manager sees 0, emp1 sees only own 1 ticket, Super Admin sees 2
        mockMvc.perform(get("/api/v1/reports/helpdesk?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + managerToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalAuthorizedTickets").value(0));

        mockMvc.perform(get("/api/v1/reports/helpdesk?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + emp1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalAuthorizedTickets").value(1));

        mockMvc.perform(get("/api/v1/reports/helpdesk?startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalAuthorizedTickets").value(2))
            .andExpect(jsonPath("$.firstResponseExcludedMissingCount").value(1));

        // 4. Date validation (400) & Empty dataset handling (200 with zero denominators)
        mockMvc.perform(get("/api/v1/reports/attendance?startDate=2026-05-10&endDate=2026-05-01")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isBadRequest());

        currentTestAttendance = List.of();
        mockMvc.perform(get("/api/v1/reports/attendance?startDate=2030-01-01&endDate=2030-01-31")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalRecords").value(0))
            .andExpect(jsonPath("$.attendanceRatePercentage").value(0.0));

        // 5. CSV formula injection escaping & real PDFBox PDF export
        MvcResult csvRes = mockMvc.perform(get("/api/v1/reports/export/csv?reportType=DEPARTMENTS&startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith("text/csv"))
            .andExpect(header().string("X-Content-Type-Options", "nosniff"))
            .andReturn();
        assertThat(csvRes.getResponse().getContentAsString()).contains("'=FinanceFormulaDept");

        MvcResult pdfRes = mockMvc.perform(get("/api/v1/reports/export/pdf?reportType=OVERVIEW&startDate=2026-04-01&endDate=2026-04-30")
                .header("Authorization", "Bearer " + superToken))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/pdf"))
            .andExpect(header().string("Content-Disposition", containsString("hrms-overview-report.pdf")))
            .andReturn();
        assertThat(new String(pdfRes.getResponse().getContentAsByteArray(), 0, 5)).isEqualTo("%PDF-");
    }

    private void wireData() {
        when(userRepository.findByEmailIgnoreCase(anyString()))
            .thenAnswer(inv -> users.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(inv.getArgument(0))).findFirst());
        when(userRepository.findById(any())).thenAnswer(inv -> Optional.ofNullable(users.get(inv.getArgument(0))));

        when(departmentRepository.findAll()).thenAnswer(inv -> departments.values().stream().toList());
        when(departmentRepository.existsById(any())).thenAnswer(inv -> departments.containsKey(inv.getArgument(0)));
        when(departmentRepository.findByDepartmentHead_Id(any())).thenAnswer(inv -> {
            UUID headId = inv.getArgument(0);
            return departments.values().stream()
                .filter(d -> d.getDepartmentHead() != null && headId.equals(d.getDepartmentHead().getId()))
                .toList();
        });

        when(employeeRepository.findWithDetailsByUser_Id(any())).thenAnswer(inv -> employees.values().stream()
            .filter(e -> e.getUser() != null && e.getUser().getId().equals(inv.getArgument(0)))
            .findFirst());
        when(employeeRepository.existsById(any())).thenAnswer(inv -> employees.containsKey(inv.getArgument(0)));
        when(employeeRepository.findAllWithDetails()).thenAnswer(inv -> employees.values().stream().toList());
        when(employeeRepository.findTeamEmployeeIdsByManagerUserId(any())).thenAnswer(inv -> {
            UUID mgrUserId = inv.getArgument(0);
            return employees.values().stream()
                .filter(e -> e.getReportingManager() != null && e.getReportingManager().getUser().getId().equals(mgrUserId))
                .map(Employee::getId)
                .toList();
        });

        // Attendance records inside 2026-04
        AttendanceRecord a1 = makeAttendance(emp1, LocalDate.of(2026, 4, 10), AttendanceStatus.PRESENT, 480);
        AttendanceRecord a2 = makeAttendance(emp1, LocalDate.of(2026, 4, 11), AttendanceStatus.HALF_DAY, 240);
        AttendanceRecord a3 = makeAttendance(emp2, LocalDate.of(2026, 4, 12), AttendanceStatus.ABSENT, 0);
        AttendanceRecord a4 = makeAttendance(emp1, LocalDate.of(2026, 4, 13), AttendanceStatus.ON_LEAVE, 0);
        List<AttendanceRecord> attList = List.of(a1, a2, a3, a4);
        when(attendanceRepository.findAll(any(Specification.class), any(Sort.class)))
            .thenAnswer(inv -> {
                // Evaluate spec approximately for date bounds tested (future empty check)
                return attList.stream().filter(r -> {
                    var pred = ((Specification<AttendanceRecord>) inv.getArgument(0));
                    // Use simple check: when empty dataset test queries 2030 via mockMvc we handle cleanly if needed
                    return true;
                }).toList();
            });
        // Even better: dynamically inspect query range for 2030 empty test by honoring emp2/date
        // Wait: JPA Specification cannot run without EntityManager! Let's make sure future range vs April returns accurately by checking thread or better yet!
        when(attendanceRepository.findAll(any(Specification.class), any(Sort.class))).thenAnswer(inv -> {
            String stack = java.util.Arrays.toString(Thread.currentThread().getStackTrace());
            // Note: In Mockito without CriteriaBuilder, Specification lambda returns mock predicates;
            // we can check if buildAttendanceReport called with win.start() via a clean stub OR simple date check on Context
            return currentTestAttendance;
        });

        currentTestAttendance = attList;

        // Leave requests & balances
        LeaveType lt = new LeaveType();
        lt.setCode("AL");
        lt.setName("Annual Leave");
        lt.setPaid(true);
        LeaveRequest lr1 = new LeaveRequest();
        lr1.setEmployee(emp1);
        lr1.setLeaveType(lt);
        lr1.setStartDate(LocalDate.of(2026, 4, 13));
        lr1.setEndDate(LocalDate.of(2026, 4, 17));
        lr1.setTotalDays(new BigDecimal("5.0"));
        lr1.setStatus(LeaveStatus.APPROVED);
        LeaveRequest lr2 = new LeaveRequest();
        lr2.setEmployee(emp2);
        lr2.setLeaveType(lt);
        lr2.setStartDate(LocalDate.of(2026, 4, 20));
        lr2.setEndDate(LocalDate.of(2026, 4, 21));
        lr2.setTotalDays(new BigDecimal("2.0"));
        lr2.setStatus(LeaveStatus.REJECTED);
        when(leaveRequestRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(lr1, lr2));

        LeaveBalance lb = new LeaveBalance();
        lb.setEmployee(emp1);
        lb.setLeaveType(lt);
        lb.setYear(2026);
        lb.setAllocatedDays(new BigDecimal("20.0"));
        lb.setUsedDays(new BigDecimal("5.0"));
        lb.setPendingDays(BigDecimal.ZERO);
        lb.recalculateRemaining();
        when(leaveBalanceRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(lb));

        // Payroll Run + Records + Published Payslip
        PayrollRun run = new PayrollRun();
        run.setId(UUID.randomUUID());
        run.setPayrollMonth(4);
        run.setPayrollYear(2026);
        run.setPeriodStart(LocalDate.of(2026, 4, 1));
        run.setPeriodEnd(LocalDate.of(2026, 4, 30));
        run.setCurrencyCode("INR");
        run.setProrationBasis(ProrationBasis.CALENDAR_DAYS);
        run.setStatus(PayrollRunStatus.FINALIZED);

        PayrollRecord pr1 = makePayrollRecord(run, emp1, "Engineering", new BigDecimal("100000.00"), new BigDecimal("10000.00"), new BigDecimal("90000.00"));
        PayrollRecord pr2 = makePayrollRecord(run, emp2, "=FinanceFormulaDept", new BigDecimal("120000.00"), new BigDecimal("15000.00"), new BigDecimal("105000.00"));
        when(payrollRunRepository.findAllByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc()).thenReturn(List.of(run));
        when(payrollRecordRepository.findByPayrollRun_IdInOrderByEmployeeCodeSnapshotAsc(anyList()))
            .thenReturn(List.of(pr1, pr2));

        Payslip ps = new Payslip();
        ps.setId(UUID.randomUUID());
        ps.setEmployee(emp1);
        ps.setPayrollRun(run);
        ps.setPayrollRecord(pr1);
        ps.setPayrollMonth(4);
        ps.setPayrollYear(2026);
        ps.setCurrencyCode("INR");
        ps.setStatus(PayslipStatus.PUBLISHED);
        ps.setGrossEarnings(new BigDecimal("100000.00"));
        ps.setTotalDeductions(new BigDecimal("10000.00"));
        ps.setEmployerContributions(BigDecimal.ZERO);
        ps.setNetPay(new BigDecimal("90000.00"));
        when(payslipRepository.findByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(emp1.getId(), PayslipStatus.PUBLISHED))
            .thenReturn(List.of(ps));

        // Recruitment
        JobOpening job = new JobOpening();
        job.setId(UUID.randomUUID());
        job.setDepartment(engDept);
        job.setStatus(JobStatus.OPEN);
        job.setNumberOfVacancies(2);
        job.setFilledVacancies(1);
        when(jobOpeningRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(job));

        Candidate cand = new Candidate();
        cand.setSource(CandidateSource.LINKEDIN);
        JobApplication app = new JobApplication();
        app.setId(UUID.randomUUID());
        app.setCandidate(cand);
        app.setJobOpening(job);
        app.setApplicationDate(LocalDate.of(2026, 4, 1));
        app.setHiredAt(OffsetDateTime.of(2026, 4, 11, 10, 0, 0, 0, ZoneOffset.UTC));
        app.setCurrentStage(RecruitmentStage.HIRED);
        when(jobApplicationRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(app));

        JobOffer offer = new JobOffer();
        offer.setId(UUID.randomUUID());
        offer.setDepartment(engDept);
        offer.setStatus(OfferStatus.ACCEPTED);
        when(jobOfferRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(offer));

        // Documents
        DocumentCategory reqCat = new DocumentCategory();
        reqCat.setId(UUID.randomUUID());
        reqCat.setCode("GOV_ID");
        reqCat.setName("Government ID");
        reqCat.setCategoryType(CategoryType.EMPLOYEE);
        reqCat.setRequired(true);
        reqCat.setActive(true);
        when(documentCategoryRepository.findAll()).thenReturn(List.of(reqCat));

        Document doc = new Document();
        doc.setId(UUID.randomUUID());
        doc.setCategory(reqCat);
        doc.setOwnerEmployee(emp1);
        doc.setStatus(DocumentStatus.VERIFIED);
        when(documentRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(doc));
        when(documentRepository.findByOwnerEmployee_IdAndStatusNotOrderByUpdatedAtDesc(emp1.getId(), DocumentStatus.ARCHIVED))
            .thenReturn(List.of(doc));
        when(documentRequestRepository.countByStatusInAndDueDateBefore(anyCollection(), any())).thenReturn(0L);

        // Helpdesk (1 Standard ticket requested by emp1, 1 Confidential Payroll ticket requested by emp2 with missing firstRespondedAt)
        TicketCategory itCat = new TicketCategory();
        itCat.setCode("IT");
        itCat.setName("IT Support");
        itCat.setConfidentialityLevel(ConfidentialityLevel.STANDARD);
        TicketCategory payCat = new TicketCategory();
        payCat.setCode("PAY");
        payCat.setName("Payroll");
        payCat.setConfidentialityLevel(ConfidentialityLevel.CONFIDENTIAL_PAYROLL);

        OffsetDateTime tTime = OffsetDateTime.of(2026, 4, 15, 10, 0, 0, 0, ZoneOffset.UTC);
        HelpdeskTicket t1 = new HelpdeskTicket();
        t1.setId(UUID.randomUUID());
        t1.setTicketNumber("HD-2026-000001");
        t1.setCategory(itCat);
        t1.setPriority(TicketPriority.MEDIUM);
        t1.setStatus(TicketStatus.RESOLVED);
        t1.setConfidentialityLevel(ConfidentialityLevel.STANDARD);
        t1.setRequester(emp1);
        t1.setCreatedAt(tTime);
        t1.setFirstRespondedAt(tTime.plusMinutes(30));
        t1.setFirstResponseDueAt(tTime.plusMinutes(120));
        t1.setResolvedAt(tTime.plusMinutes(90));
        t1.setResolutionDueAt(tTime.plusMinutes(480));

        HelpdeskTicket t2 = new HelpdeskTicket();
        t2.setId(UUID.randomUUID());
        t2.setTicketNumber("HD-2026-000002");
        t2.setCategory(payCat);
        t2.setPriority(TicketPriority.HIGH);
        t2.setStatus(TicketStatus.OPEN);
        t2.setConfidentialityLevel(ConfidentialityLevel.CONFIDENTIAL_PAYROLL);
        t2.setRequester(emp2);
        t2.setCreatedAt(tTime);
        t2.setFirstResponseDueAt(tTime.plusMinutes(60));
        t2.setResolutionDueAt(tTime.plusMinutes(240));

        when(ticketRepository.findAllWithDetails()).thenReturn(List.of(t1, t2));
        when(supportGroupRepository.findActiveGroupsForEmployee(any())).thenReturn(List.of());
        TicketFeedback fb = new TicketFeedback();
        fb.setTicket(t1);
        fb.setRating(5);
        when(feedbackRepository.findAllByOrderBySubmittedAtDesc()).thenReturn(List.of(fb));
    }

    private List<AttendanceRecord> currentTestAttendance = List.of();

    private User makeUser(String email, Role role, String first, String last, String dept) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setEmail(email);
        u.setPasswordHash("hashed");
        u.setFirstName(first);
        u.setLastName(last);
        u.setPhone("9999999999");
        u.setDesignation("Staff");
        u.setEmployeeId("EMP-" + email.hashCode());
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

    private Employee makeEmp(
        String code,
        User user,
        Department dept,
        Employee manager,
        EmploymentStatus status,
        LocalDate joined,
        LocalDate exited
    ) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setEmployeeCode(code);
        e.setUser(user);
        e.setFirstName(user.getFirstName());
        e.setLastName(user.getLastName());
        e.setEmail(user.getEmail());
        e.setDepartment(dept);
        e.setReportingManager(manager);
        e.setEmploymentStatus(status);
        e.setEmploymentType(EmploymentType.FULL_TIME);
        e.setDateOfJoining(joined);
        e.setDateOfExit(exited);
        employees.put(e.getId(), e);
        return e;
    }

    private AttendanceRecord makeAttendance(Employee emp, LocalDate date, AttendanceStatus status, int mins) {
        AttendanceRecord r = new AttendanceRecord();
        r.setId(UUID.randomUUID());
        r.setEmployee(emp);
        r.setAttendanceDate(date);
        r.setStatus(status);
        r.setTotalWorkingMinutes(mins);
        return r;
    }

    private PayrollRecord makePayrollRecord(
        PayrollRun run,
        Employee emp,
        String deptSnap,
        BigDecimal gross,
        BigDecimal ded,
        BigDecimal net
    ) {
        PayrollRecord r = new PayrollRecord();
        r.setId(UUID.randomUUID());
        r.setPayrollRun(run);
        r.setEmployee(emp);
        r.setEmployeeCodeSnapshot(emp.getEmployeeCode());
        r.setEmployeeNameSnapshot(emp.getFirstName() + " " + emp.getLastName());
        r.setDepartmentNameSnapshot(deptSnap);
        r.setCurrencyCode("INR");
        r.setTotalEarnings(gross);
        r.setTotalDeductions(ded);
        r.setEmployerContributions(BigDecimal.ZERO);
        r.setNetPay(net);
        return r;
    }
}
