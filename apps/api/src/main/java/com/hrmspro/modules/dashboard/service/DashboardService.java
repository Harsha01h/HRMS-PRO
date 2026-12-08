package com.hrmspro.modules.dashboard.service;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.dto.AttendanceRecordResponse;
import com.hrmspro.modules.attendance.dto.TodayAttendanceResponse;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.repository.DailyAttendanceTrendProjection;
import com.hrmspro.modules.attendance.repository.StatusAggregateProjection;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.dashboard.domain.ActivityEvent;
import com.hrmspro.modules.dashboard.dto.ActivityFeedItemResponse;
import com.hrmspro.modules.dashboard.dto.AttendanceTrendsResponse;
import com.hrmspro.modules.dashboard.dto.DashboardSummaryResponse;
import com.hrmspro.modules.dashboard.dto.DepartmentDistributionItem;
import com.hrmspro.modules.dashboard.dto.EmployeeGrowthResponse;
import com.hrmspro.modules.dashboard.dto.LeaveSummaryDashboardResponse;
import com.hrmspro.modules.dashboard.dto.UpcomingEventResponse;
import com.hrmspro.modules.dashboard.repository.ActivityEventRepository;
import com.hrmspro.modules.documents.dto.DocumentSummaryResponse;
import com.hrmspro.modules.documents.service.DocumentReportService;
import com.hrmspro.modules.helpdesk.domain.HelpdeskTicket;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import com.hrmspro.modules.helpdesk.domain.TicketStatus;
import com.hrmspro.modules.helpdesk.repository.HelpdeskTicketRepository;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.dto.LeaveBalanceResponse;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.leave.service.LeaveService;
import com.hrmspro.modules.payroll.domain.PayrollRun;
import com.hrmspro.modules.payroll.domain.PayrollRunStatus;
import com.hrmspro.modules.payroll.domain.Payslip;
import com.hrmspro.modules.payroll.domain.PayslipStatus;
import com.hrmspro.modules.payroll.repository.PayrollRunRepository;
import com.hrmspro.modules.payroll.repository.PayslipRepository;
import com.hrmspro.modules.recruitment.domain.InterviewStatus;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.OfferStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.repository.InterviewRepository;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOfferRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final int MAX_TREND_DAYS = 90;
    private static final int MAX_GROWTH_MONTHS = 24;
    private static final int MAX_FEED_SIZE = 30;

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendancePolicyRepository attendancePolicyRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final ActivityEventRepository activityEventRepository;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final ObjectProvider<PayrollRunRepository> payrollRunRepositoryProvider;
    private final ObjectProvider<PayslipRepository> payslipRepositoryProvider;
    private final ObjectProvider<JobOpeningRepository> jobOpeningRepositoryProvider;
    private final ObjectProvider<JobOfferRepository> jobOfferRepositoryProvider;
    private final ObjectProvider<JobApplicationRepository> jobApplicationRepositoryProvider;
    private final ObjectProvider<InterviewRepository> interviewRepositoryProvider;
    private final ObjectProvider<DocumentReportService> documentReportServiceProvider;
    private final ObjectProvider<HelpdeskTicketRepository> helpdeskTicketRepositoryProvider;
    private final Clock clock;

    public DashboardService(
        EmployeeRepository employeeRepository,
        DepartmentRepository departmentRepository,
        AttendanceRecordRepository attendanceRecordRepository,
        AttendancePolicyRepository attendancePolicyRepository,
        LeaveRequestRepository leaveRequestRepository,
        ActivityEventRepository activityEventRepository,
        AttendanceService attendanceService,
        LeaveService leaveService,
        ObjectProvider<PayrollRunRepository> payrollRunRepositoryProvider,
        ObjectProvider<PayslipRepository> payslipRepositoryProvider,
        ObjectProvider<JobOpeningRepository> jobOpeningRepositoryProvider,
        ObjectProvider<JobOfferRepository> jobOfferRepositoryProvider,
        ObjectProvider<JobApplicationRepository> jobApplicationRepositoryProvider,
        ObjectProvider<InterviewRepository> interviewRepositoryProvider,
        ObjectProvider<DocumentReportService> documentReportServiceProvider,
        ObjectProvider<HelpdeskTicketRepository> helpdeskTicketRepositoryProvider,
        Clock clock
    ) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.attendancePolicyRepository = attendancePolicyRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.activityEventRepository = activityEventRepository;
        this.attendanceService = attendanceService;
        this.leaveService = leaveService;
        this.payrollRunRepositoryProvider = payrollRunRepositoryProvider;
        this.payslipRepositoryProvider = payslipRepositoryProvider;
        this.jobOpeningRepositoryProvider = jobOpeningRepositoryProvider;
        this.jobOfferRepositoryProvider = jobOfferRepositoryProvider;
        this.jobApplicationRepositoryProvider = jobApplicationRepositoryProvider;
        this.interviewRepositoryProvider = interviewRepositoryProvider;
        this.documentReportServiceProvider = documentReportServiceProvider;
        this.helpdeskTicketRepositoryProvider = helpdeskTicketRepositoryProvider;
        this.clock = clock;
    }

    @Transactional
    public DashboardSummaryResponse getSummary(AuthUserPrincipal principal) {
        User currentUser = requireUser(principal);
        String timezone = resolveBusinessTimezone();
        ZoneId zone = ZoneId.of(timezone);
        LocalDate today = OffsetDateTime.now(clock).atZoneSameInstant(zone).toLocalDate();
        LocalDate monthStart = today.withDayOfMonth(1);

        Employee currentEmployee = employeeRepository.findWithDetailsByUser_Id(currentUser.getId()).orElse(null);

        DashboardSummaryResponse.AdminMetrics adminMetrics = null;
        DashboardSummaryResponse.ManagerMetrics managerMetrics = null;
        DashboardSummaryResponse.EmployeeMetrics employeeMetrics = null;

        if (isAdmin(currentUser.getRole())) {
            adminMetrics = buildAdminMetrics(today, monthStart, zone, principal);
        } else if (currentUser.getRole() == Role.SENIOR_MANAGER) {
            managerMetrics = buildManagerMetrics(currentUser.getId(), today, monthStart);
        }

        if (currentEmployee != null) {
            employeeMetrics = buildEmployeeMetrics(currentEmployee, monthStart, today, principal);
        }

        return new DashboardSummaryResponse(
            currentUser.getRole(),
            timezone,
            today,
            adminMetrics,
            managerMetrics,
            employeeMetrics
        );
    }

    public AttendanceTrendsResponse getAttendanceTrends(
        LocalDate startDate,
        LocalDate endDate,
        Integer days,
        AuthUserPrincipal principal
    ) {
        User currentUser = requireUser(principal);
        LocalDate today = currentBusinessDate();

        int resolvedDays = days != null ? days : 7;
        if (resolvedDays < 1 || resolvedDays > MAX_TREND_DAYS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Days parameter must be between 1 and " + MAX_TREND_DAYS + ".");
        }

        LocalDate resolvedEnd = endDate != null ? endDate : today;
        LocalDate resolvedStart = startDate != null ? startDate : resolvedEnd.minusDays(resolvedDays - 1L);
        if (resolvedStart.isAfter(resolvedEnd)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
        }
        if (resolvedStart.plusDays(MAX_TREND_DAYS).isBefore(resolvedEnd)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Attendance trend range cannot exceed " + MAX_TREND_DAYS + " days.");
        }

        List<DailyAttendanceTrendProjection> raw;
        if (isAdmin(currentUser.getRole())) {
            raw = attendanceRecordRepository.aggregateDailyTrends(resolvedStart, resolvedEnd);
        } else if (currentUser.getRole() == Role.SENIOR_MANAGER) {
            List<UUID> teamIds = employeeRepository.findTeamEmployeeIdsByManagerUserId(currentUser.getId());
            raw = teamIds.isEmpty()
                ? List.of()
                : attendanceRecordRepository.aggregateDailyTrendsForEmployees(teamIds, resolvedStart, resolvedEnd);
        } else {
            Employee self = requireCurrentEmployee(currentUser);
            raw = attendanceRecordRepository.aggregateDailyTrendsForEmployees(List.of(self.getId()), resolvedStart, resolvedEnd);
        }

        Map<LocalDate, DailyAttendanceTrendProjection> byDate = new LinkedHashMap<>();
        for (DailyAttendanceTrendProjection item : raw) {
            byDate.put(item.getAttendanceDate(), item);
        }

        long totalPresent = 0;
        long totalLate = 0;
        long totalHalf = 0;
        long totalAbsent = 0;
        long totalOnLeave = 0;
        long totalWorkedMinutes = 0;

        List<AttendanceTrendsResponse.DailyPoint> points = new ArrayList<>();
        LocalDate cursor = resolvedStart;
        while (!cursor.isAfter(resolvedEnd)) {
            DailyAttendanceTrendProjection p = byDate.get(cursor);
            long present = p != null ? safeLong(p.getPresentCount()) : 0;
            long late = p != null ? safeLong(p.getLateCount()) : 0;
            long halfDay = p != null ? safeLong(p.getHalfDayCount()) : 0;
            long absent = p != null ? safeLong(p.getAbsentCount()) : 0;
            long onLeave = p != null ? safeLong(p.getOnLeaveCount()) : 0;
            long mins = p != null ? safeLong(p.getTotalWorkingMinutes()) : 0;

            totalPresent += present;
            totalLate += late;
            totalHalf += halfDay;
            totalAbsent += absent;
            totalOnLeave += onLeave;
            totalWorkedMinutes += mins;

            long worked = present + late + halfDay;
            double avgHours = worked > 0 ? roundTwoDecimals((double) mins / (worked * 60.0)) : 0.0;
            double pct = calculateAttendancePercentage(present, late, halfDay, absent);

            points.add(new AttendanceTrendsResponse.DailyPoint(
                cursor,
                present,
                late,
                halfDay,
                absent,
                onLeave,
                avgHours,
                pct
            ));
            cursor = cursor.plusDays(1);
        }

        long totalWorked = totalPresent + totalLate + totalHalf;
        double overallAvgHours = totalWorked > 0
            ? roundTwoDecimals((double) totalWorkedMinutes / (totalWorked * 60.0))
            : 0.0;
        double overallPct = calculateAttendancePercentage(totalPresent, totalLate, totalHalf, totalAbsent);

        return new AttendanceTrendsResponse(
            resolvedStart,
            resolvedEnd,
            totalPresent,
            totalLate,
            totalHalf,
            totalAbsent,
            totalOnLeave,
            overallAvgHours,
            overallPct,
            points
        );
    }

    public LeaveSummaryDashboardResponse getLeaveSummary(
        LocalDate startDate,
        LocalDate endDate,
        AuthUserPrincipal principal
    ) {
        User currentUser = requireUser(principal);
        LocalDate today = currentBusinessDate();
        LocalDate resolvedStart = startDate != null ? startDate : today.withDayOfYear(1);
        LocalDate resolvedEnd = endDate != null ? endDate : today.withMonth(12).withDayOfMonth(31);
        if (resolvedStart.isAfter(resolvedEnd)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
        }

        long pending = 0;
        long approved = 0;
        long rejected = 0;
        long cancelled = 0;
        List<Object[]> typeRows;

        if (isAdmin(currentUser.getRole())) {
            pending = leaveRequestRepository.countByStatus(LeaveStatus.PENDING);
            approved = leaveRequestRepository.countByStatus(LeaveStatus.APPROVED);
            rejected = leaveRequestRepository.countByStatus(LeaveStatus.REJECTED);
            cancelled = leaveRequestRepository.countByStatus(LeaveStatus.CANCELLED);
            typeRows = leaveRequestRepository.summarizeByLeaveType(resolvedStart, resolvedEnd);
        } else if (currentUser.getRole() == Role.SENIOR_MANAGER) {
            List<UUID> teamIds = employeeRepository.findTeamEmployeeIdsByManagerUserId(currentUser.getId());
            if (!teamIds.isEmpty()) {
                pending = leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.PENDING);
                approved = leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.APPROVED);
                rejected = leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.REJECTED);
                cancelled = leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.CANCELLED);
                typeRows = leaveRequestRepository.summarizeByLeaveTypeForEmployees(teamIds, resolvedStart, resolvedEnd);
            } else {
                typeRows = List.of();
            }
        } else {
            Employee self = requireCurrentEmployee(currentUser);
            pending = leaveRequestRepository.countByEmployee_IdAndStatus(self.getId(), LeaveStatus.PENDING);
            approved = leaveRequestRepository.countByEmployee_IdAndStatus(self.getId(), LeaveStatus.APPROVED);
            rejected = leaveRequestRepository.countByEmployee_IdAndStatus(self.getId(), LeaveStatus.REJECTED);
            cancelled = leaveRequestRepository.countByEmployee_IdAndStatus(self.getId(), LeaveStatus.CANCELLED);
            typeRows = leaveRequestRepository.summarizeByLeaveTypeForEmployees(List.of(self.getId()), resolvedStart, resolvedEnd);
        }

        List<LeaveSummaryDashboardResponse.TypeBreakdown> byType = typeRows.stream()
            .map(row -> new LeaveSummaryDashboardResponse.TypeBreakdown(
                (String) row[0],
                (String) row[1],
                ((Number) row[2]).longValue(),
                row[3] instanceof BigDecimal bd ? bd : BigDecimal.valueOf(((Number) row[3]).doubleValue())
            ))
            .toList();

        return new LeaveSummaryDashboardResponse(
            resolvedStart,
            resolvedEnd,
            pending,
            approved,
            rejected,
            cancelled,
            byType
        );
    }

    public List<DepartmentDistributionItem> getDepartmentDistribution() {
        return employeeRepository.countDepartmentDistribution().stream()
            .map(row -> new DepartmentDistributionItem(
                (String) row[0],
                (String) row[1],
                ((Number) row[2]).longValue(),
                ((Number) row[3]).longValue()
            ))
            .toList();
    }

    public EmployeeGrowthResponse getEmployeeGrowth(Integer months) {
        int resolvedMonths = months != null ? months : 6;
        if (resolvedMonths < 1 || resolvedMonths > MAX_GROWTH_MONTHS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Months parameter must be between 1 and " + MAX_GROWTH_MONTHS + ".");
        }

        YearMonth endMonth = YearMonth.from(currentBusinessDate());
        YearMonth startMonth = endMonth.minusMonths(resolvedMonths - 1L);

        List<LocalDate> joiningDates = employeeRepository.findAllJoiningDatesOrdered();
        long priorEmployees = 0;
        Map<YearMonth, Long> newByMonth = new LinkedHashMap<>();
        YearMonth cursor = startMonth;
        while (!cursor.isAfter(endMonth)) {
            newByMonth.put(cursor, 0L);
            cursor = cursor.plusMonths(1);
        }

        for (LocalDate joined : joiningDates) {
            YearMonth jm = YearMonth.from(joined);
            if (jm.isBefore(startMonth)) {
                priorEmployees++;
            } else if (!jm.isAfter(endMonth)) {
                newByMonth.computeIfPresent(jm, (k, v) -> v + 1L);
            }
        }

        long cumulative = priorEmployees;
        List<EmployeeGrowthResponse.MonthlyGrowthPoint> points = new ArrayList<>();
        for (Map.Entry<YearMonth, Long> entry : newByMonth.entrySet()) {
            cumulative += entry.getValue();
            points.add(new EmployeeGrowthResponse.MonthlyGrowthPoint(
                entry.getKey().toString(),
                entry.getValue(),
                cumulative
            ));
        }

        return new EmployeeGrowthResponse(employeeRepository.count(), points);
    }

    public PageResponse<ActivityFeedItemResponse> getRecentActivity(
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        User currentUser = requireUser(principal);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_FEED_SIZE);
        Pageable pageable = PageRequest.of(boundedPage, boundedSize);

        Page<ActivityEvent> events;
        if (isAdmin(currentUser.getRole())) {
            events = activityEventRepository.findAllByOrderByOccurredAtDesc(pageable);
        } else if (currentUser.getRole() == Role.SENIOR_MANAGER) {
            List<UUID> teamIds = employeeRepository.findTeamEmployeeIdsByManagerUserId(currentUser.getId());
            List<UUID> headedDeptIds = departmentRepository.findByDepartmentHead_Id(currentUser.getId())
                .stream()
                .map(Department::getId)
                .toList();
            Employee self = employeeRepository.findWithDetailsByUser_Id(currentUser.getId()).orElse(null);

            List<UUID> scopedEmpIds = new ArrayList<>(teamIds);
            if (self != null) {
                scopedEmpIds.add(self.getId());
            }
            if (scopedEmpIds.isEmpty()) {
                scopedEmpIds.add(new UUID(0L, 0L));
            }
            List<UUID> safeDeptIds = headedDeptIds.isEmpty() ? List.of(new UUID(0L, 0L)) : headedDeptIds;
            events = activityEventRepository.findManagerScopedActivity(
                scopedEmpIds,
                safeDeptIds,
                currentUser.getId(),
                pageable
            );
        } else {
            Employee self = requireCurrentEmployee(currentUser);
            events = activityEventRepository.findByTargetEmployeeIdOrderByOccurredAtDesc(self.getId(), pageable);
        }

        return PageResponse.from(events.map(ev -> toActivityDto(ev, currentUser.getRole())));
    }

    public List<UpcomingEventResponse> getUpcomingEvents(Integer days, AuthUserPrincipal principal) {
        User currentUser = requireUser(principal);
        int resolvedDays = days != null ? days : 30;
        if (resolvedDays < 1 || resolvedDays > MAX_TREND_DAYS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Days parameter must be between 1 and " + MAX_TREND_DAYS + ".");
        }

        LocalDate today = currentBusinessDate();
        LocalDate end = today.plusDays(resolvedDays);
        Pageable top = PageRequest.of(0, 8);

        List<LeaveRequest> upcoming;
        if (isAdmin(currentUser.getRole())) {
            upcoming = leaveRequestRepository.findUpcomingApprovedLeaves(today, end, top);
        } else if (currentUser.getRole() == Role.SENIOR_MANAGER) {
            List<UUID> teamIds = employeeRepository.findTeamEmployeeIdsByManagerUserId(currentUser.getId());
            upcoming = teamIds.isEmpty()
                ? List.of()
                : leaveRequestRepository.findUpcomingApprovedLeavesForEmployees(teamIds, today, end, top);
        } else {
            Employee self = requireCurrentEmployee(currentUser);
            upcoming = leaveRequestRepository.findUpcomingApprovedLeavesForEmployees(List.of(self.getId()), today, end, top);
        }

        String leaveRoute = currentUser.getRole() == Role.SENIOR_MANAGER ? "/leave-approval" : "/leave";
        return upcoming.stream()
            .map(lr -> {
                Employee emp = lr.getEmployee();
                String empName = (emp.getFirstName() + " " + emp.getLastName()).trim();
                String deptName = emp.getDepartment() != null ? emp.getDepartment().getDepartmentName() : "Unassigned";
                return new UpcomingEventResponse(
                    lr.getId(),
                    empName + " (" + emp.getEmployeeCode() + ")",
                    lr.getLeaveType().getName() + (lr.isHalfDay() ? " (Half day)" : ""),
                    lr.getStartDate(),
                    lr.getEndDate(),
                    lr.getTotalDays(),
                    deptName,
                    leaveRoute
                );
            })
            .toList();
    }

    private DashboardSummaryResponse.AdminMetrics buildAdminMetrics(
        LocalDate today,
        LocalDate monthStart,
        ZoneId zone,
        AuthUserPrincipal principal
    ) {
        long totalEmployees = employeeRepository.count();
        long activeEmployees = employeeRepository.countByEmploymentStatus(EmploymentStatus.ACTIVE);
        long inactiveEmployees = employeeRepository.countByEmploymentStatus(EmploymentStatus.INACTIVE);
        long terminatedEmployees = employeeRepository.countByEmploymentStatus(EmploymentStatus.TERMINATED);
        long onLeaveStatusEmployees = employeeRepository.countByEmploymentStatus(EmploymentStatus.ON_LEAVE);

        long totalDepartments = departmentRepository.count();
        long activeDepartments = departmentRepository.countByStatus(DepartmentStatus.ACTIVE);

        StatusCounts todayAtt = toStatusCounts(attendanceRecordRepository.aggregateStatusSummary(today, today));
        long approvedLeaveToday = leaveRequestRepository.countDistinctEmployeesOnApprovedLeave(today);
        long onLeaveToday = Math.max(todayAtt.onLeave, approvedLeaveToday);

        StatusCounts monthAtt = toStatusCounts(attendanceRecordRepository.aggregateStatusSummary(monthStart, today));
        long monthDenominator = monthAtt.present + monthAtt.late + monthAtt.halfDay + monthAtt.absent;
        double attendancePct = calculateAttendancePercentage(monthAtt.present, monthAtt.late, monthAtt.halfDay, monthAtt.absent);

        long pendingLeaves = leaveRequestRepository.countByStatus(LeaveStatus.PENDING);
        long approvedLeaves = leaveRequestRepository.countByStatus(LeaveStatus.APPROVED);
        long rejectedLeaves = leaveRequestRepository.countByStatus(LeaveStatus.REJECTED);

        OffsetDateTime thirtyDaysAgo = today.minusDays(30).atStartOfDay(zone).toOffsetDateTime();
        long recentAdditions = employeeRepository.countByCreatedAtGreaterThanEqual(thirtyDaysAgo);

        PayrollRun latestRun = payrollRunRepositoryProvider.getIfAvailable() != null
            ? payrollRunRepositoryProvider.getIfAvailable().findTopByOrderByPayrollYearDescPayrollMonthDescCreatedAtDesc().orElse(null)
            : null;
        String latestPayrollPeriod = latestRun != null
            ? String.format("%02d/%d", latestRun.getPayrollMonth(), latestRun.getPayrollYear())
            : null;
        String latestPayrollStatus = latestRun != null ? latestRun.getStatus().name() : null;
        long latestPayrollEmployees = latestRun != null ? latestRun.getTotalEmployees() : 0L;
        boolean payrollActionRequired = latestRun != null && (
            latestRun.getStatus() == PayrollRunStatus.CALCULATED
                || latestRun.getStatus() == PayrollRunStatus.APPROVED
                || latestRun.getStatus() == PayrollRunStatus.FAILED
        );

        JobOpeningRepository jobRepo = jobOpeningRepositoryProvider.getIfAvailable();
        JobOfferRepository offerRepo = jobOfferRepositoryProvider.getIfAvailable();
        JobApplicationRepository appRepo = jobApplicationRepositoryProvider.getIfAvailable();
        long openJobsCount = jobRepo != null ? jobRepo.countByStatus(JobStatus.OPEN) : 0L;
        long openVacanciesCount = jobRepo != null ? jobRepo.sumVacanciesByStatus(JobStatus.OPEN) : 0L;
        long pendingOffersCount = offerRepo != null
            ? offerRepo.countByStatusIn(java.util.List.of(OfferStatus.PENDING_APPROVAL, OfferStatus.APPROVED, OfferStatus.RELEASED))
            : 0L;
        long monthlyHiresCount = appRepo != null ? appRepo.countByCurrentStage(RecruitmentStage.HIRED) : 0L;

        DocumentReportService docReport = documentReportServiceProvider.getIfAvailable();
        DocumentSummaryResponse docSummary = docReport != null ? docReport.getSummary(principal) : null;
        long pendingDocumentVerificationsCount = docSummary != null ? docSummary.pendingVerificationDocuments() : 0L;
        long expiringDocumentsCount = docSummary != null ? docSummary.expiringSoonDocuments() : 0L;
        long expiredDocumentsCount = docSummary != null ? docSummary.expiredDocuments() : 0L;
        long overdueDocumentRequestsCount = docSummary != null ? docSummary.overdueDocumentRequests() : 0L;

        long openSupportTicketsCount = 0L;
        long urgentSupportTicketsCount = 0L;
        long overdueSupportTicketsCount = 0L;
        long slaBreachedTicketsCount = 0L;
        HelpdeskTicketRepository hdRepo = helpdeskTicketRepositoryProvider.getIfAvailable();
        if (hdRepo != null) {
            OffsetDateTime now = OffsetDateTime.now(clock);
            var activeHd = java.util.EnumSet.of(
                TicketStatus.OPEN,
                TicketStatus.ASSIGNED,
                TicketStatus.IN_PROGRESS,
                TicketStatus.WAITING_FOR_EMPLOYEE,
                TicketStatus.REOPENED
            );
            for (HelpdeskTicket t : hdRepo.findAll()) {
                if (activeHd.contains(t.getStatus())) {
                    openSupportTicketsCount++;
                    if (t.getPriority() == TicketPriority.URGENT) urgentSupportTicketsCount++;
                    boolean paused = t.getStatus() == TicketStatus.WAITING_FOR_EMPLOYEE && t.isSlaPauseOnWaiting();
                    if (!paused && ((t.getFirstRespondedAt() == null && now.isAfter(t.getFirstResponseDueAt())) || now.isAfter(t.getResolutionDueAt()))) {
                        overdueSupportTicketsCount++;
                    }
                }
                if (t.isFirstResponseBreached() || t.isResolutionBreached()) {
                    slaBreachedTicketsCount++;
                }
            }
        }

        return new DashboardSummaryResponse.AdminMetrics(
            totalEmployees,
            activeEmployees,
            inactiveEmployees,
            terminatedEmployees,
            onLeaveStatusEmployees,
            totalDepartments,
            activeDepartments,
            todayAtt.present + todayAtt.late + todayAtt.halfDay,
            todayAtt.present,
            todayAtt.late,
            todayAtt.halfDay,
            todayAtt.absent,
            onLeaveToday,
            monthDenominator > 0,
            attendancePct,
            pendingLeaves,
            approvedLeaves,
            rejectedLeaves,
            recentAdditions,
            latestPayrollPeriod,
            latestPayrollStatus,
            latestPayrollEmployees,
            payrollActionRequired,
            openJobsCount,
            openVacanciesCount,
            pendingOffersCount,
            monthlyHiresCount,
            pendingDocumentVerificationsCount,
            expiringDocumentsCount,
            expiredDocumentsCount,
            overdueDocumentRequestsCount,
            openSupportTicketsCount,
            urgentSupportTicketsCount,
            overdueSupportTicketsCount,
            slaBreachedTicketsCount
        );
    }

    private DashboardSummaryResponse.ManagerMetrics buildManagerMetrics(
        UUID managerUserId,
        LocalDate today,
        LocalDate monthStart
    ) {
        List<UUID> teamIds = employeeRepository.findTeamEmployeeIdsByManagerUserId(managerUserId);
        if (teamIds.isEmpty()) {
            return new DashboardSummaryResponse.ManagerMetrics(
                0, 0, 0, 0, 0, 0, 0, 0, false, 0.0, 0, 0, 0
            );
        }

        long activeTeam = employeeRepository.countByIdInAndEmploymentStatus(teamIds, EmploymentStatus.ACTIVE);
        StatusCounts todayAtt = toStatusCounts(attendanceRecordRepository.aggregateStatusSummaryForEmployees(teamIds, today, today));
        long approvedLeaveToday = leaveRequestRepository.countDistinctEmployeesOnApprovedLeaveForEmployees(teamIds, today);
        long onLeaveToday = Math.max(todayAtt.onLeave, approvedLeaveToday);

        StatusCounts monthAtt = toStatusCounts(attendanceRecordRepository.aggregateStatusSummaryForEmployees(teamIds, monthStart, today));
        long denom = monthAtt.present + monthAtt.late + monthAtt.halfDay + monthAtt.absent;
        double pct = calculateAttendancePercentage(monthAtt.present, monthAtt.late, monthAtt.halfDay, monthAtt.absent);

        long pending = leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.PENDING);
        long approved = leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.APPROVED);
        long rejected = leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.REJECTED);

        return new DashboardSummaryResponse.ManagerMetrics(
            teamIds.size(),
            activeTeam,
            todayAtt.present + todayAtt.late + todayAtt.halfDay,
            todayAtt.present,
            todayAtt.late,
            todayAtt.halfDay,
            todayAtt.absent,
            onLeaveToday,
            denom > 0,
            pct,
            pending,
            approved,
            rejected
        );
    }

    private DashboardSummaryResponse.EmployeeMetrics buildEmployeeMetrics(
        Employee employee,
        LocalDate monthStart,
        LocalDate today,
        AuthUserPrincipal principal
    ) {
        TodayAttendanceResponse todayAtt = attendanceService.getMyToday(principal);
        AttendanceRecordResponse todayRec = todayAtt.record();

        StatusCounts monthAtt = toStatusCounts(
            attendanceRecordRepository.aggregateStatusSummaryByEmployee(employee.getId(), monthStart, today)
        );
        long denom = monthAtt.present + monthAtt.late + monthAtt.halfDay + monthAtt.absent;
        double pct = calculateAttendancePercentage(monthAtt.present, monthAtt.late, monthAtt.halfDay, monthAtt.absent);

        long pendingLeaves = leaveRequestRepository.countByEmployee_IdAndStatus(employee.getId(), LeaveStatus.PENDING);
        long approvedLeaves = leaveRequestRepository.countByEmployee_IdAndStatus(employee.getId(), LeaveStatus.APPROVED);
        long rejectedLeaves = leaveRequestRepository.countByEmployee_IdAndStatus(employee.getId(), LeaveStatus.REJECTED);

        List<LeaveBalanceResponse> balances = leaveService.getMyBalances(today.getYear(), principal);

        Payslip latestPayslip = payslipRepositoryProvider.getIfAvailable() != null
            ? payslipRepositoryProvider.getIfAvailable()
                .findTopByEmployee_IdAndStatusOrderByPayrollYearDescPayrollMonthDesc(employee.getId(), PayslipStatus.PUBLISHED)
                .orElse(null)
            : null;
        UUID latestPayslipId = latestPayslip != null ? latestPayslip.getId() : null;
        String latestPayslipNumber = latestPayslip != null ? latestPayslip.getPayslipNumber() : null;
        String latestPayslipPeriod = latestPayslip != null
            ? String.format("%02d/%d", latestPayslip.getPayrollMonth(), latestPayslip.getPayrollYear())
            : null;

        InterviewRepository interviewRepo = interviewRepositoryProvider.getIfAvailable();
        long upcomingAssignedInterviewsCount = interviewRepo != null && employee.getUser() != null
            ? interviewRepo.countUpcomingForInterviewerUser(
                employee.getUser().getId(),
                java.util.List.of(InterviewStatus.SCHEDULED, InterviewStatus.RESCHEDULED),
                OffsetDateTime.now(clock)
            )
            : 0L;

        DocumentReportService docReport = documentReportServiceProvider.getIfAvailable();
        DocumentSummaryResponse docSummary = docReport != null ? docReport.getSummary(principal) : null;
        long pendingDocumentRequestsCount = docSummary != null ? docSummary.pendingDocumentRequests() : 0L;
        long rejectedDocumentsCount = docSummary != null ? docSummary.rejectedDocuments() : 0L;
        long expiringDocumentsCount = docSummary != null ? docSummary.expiringSoonDocuments() : 0L;
        long pendingPolicyAcknowledgmentsCount = docSummary != null ? docSummary.pendingPolicyAcknowledgments() : 0L;

        long myOpenTicketsCount = 0L;
        long myWaitingReplyTicketsCount = 0L;
        long myRecentlyResolvedTicketsCount = 0L;
        HelpdeskTicketRepository hdRepo = helpdeskTicketRepositoryProvider.getIfAvailable();
        if (hdRepo != null) {
            myOpenTicketsCount = hdRepo.countByRequester_IdAndStatusIn(
                employee.getId(),
                java.util.List.of(TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.REOPENED, TicketStatus.WAITING_FOR_EMPLOYEE)
            );
            myWaitingReplyTicketsCount = hdRepo.countByRequester_IdAndStatusIn(
                employee.getId(),
                java.util.List.of(TicketStatus.WAITING_FOR_EMPLOYEE)
            );
            myRecentlyResolvedTicketsCount = hdRepo.countByRequester_IdAndStatusIn(
                employee.getId(),
                java.util.List.of(TicketStatus.RESOLVED)
            );
        }

        return new DashboardSummaryResponse.EmployeeMetrics(
            employee.getEmployeeCode(),
            (employee.getFirstName() + " " + employee.getLastName()).trim(),
            employee.getDepartment() != null ? employee.getDepartment().getDepartmentName() : "Unassigned",
            employee.getDesignation(),
            todayRec != null ? todayRec.status() : null,
            todayAtt.checkedIn(),
            todayAtt.checkedOut(),
            todayAtt.canCheckIn(),
            todayAtt.canCheckOut(),
            todayRec != null ? todayRec.checkInTime() : null,
            todayRec != null ? todayRec.checkOutTime() : null,
            todayRec != null ? todayRec.totalWorkingMinutes() : null,
            todayRec != null ? todayRec.lateMinutes() : null,
            monthAtt.present,
            monthAtt.late,
            monthAtt.halfDay,
            monthAtt.absent,
            monthAtt.onLeave,
            denom > 0,
            pct,
            pendingLeaves,
            approvedLeaves,
            rejectedLeaves,
            balances,
            latestPayslipId,
            latestPayslipNumber,
            latestPayslipPeriod,
            upcomingAssignedInterviewsCount,
            pendingDocumentRequestsCount,
            rejectedDocumentsCount,
            expiringDocumentsCount,
            pendingPolicyAcknowledgmentsCount,
            myOpenTicketsCount,
            myWaitingReplyTicketsCount,
            myRecentlyResolvedTicketsCount
        );
    }

    private ActivityFeedItemResponse toActivityDto(ActivityEvent event, Role role) {
        String actionUrl = event.getActionUrl();
        if (role == Role.SENIOR_MANAGER && "/leave".equals(actionUrl)) {
            actionUrl = "/leave-approval";
        } else if (role == Role.EMPLOYEE) {
            if ("/employees".equals(actionUrl)) {
                actionUrl = "/my-profile";
            }
        }
        return new ActivityFeedItemResponse(
            event.getId(),
            event.getEventType(),
            event.getTitle(),
            event.getDescription(),
            event.getActorName(),
            event.getRelatedEntityType(),
            event.getRelatedEntityId(),
            actionUrl,
            event.getOccurredAt()
        );
    }

    private StatusCounts toStatusCounts(List<StatusAggregateProjection> aggregates) {
        long present = 0;
        long late = 0;
        long halfDay = 0;
        long absent = 0;
        long onLeave = 0;
        for (StatusAggregateProjection p : aggregates) {
            long c = p.getCount() != null ? p.getCount() : 0L;
            switch (p.getStatus()) {
                case PRESENT -> present += c;
                case LATE -> late += c;
                case HALF_DAY -> halfDay += c;
                case ABSENT -> absent += c;
                case ON_LEAVE -> onLeave += c;
                default -> {}
            }
        }
        return new StatusCounts(present, late, halfDay, absent, onLeave);
    }

    private double calculateAttendancePercentage(long present, long late, long halfDay, long absent) {
        long denominator = present + late + halfDay + absent;
        if (denominator <= 0) {
            return 0.0;
        }
        double effective = present + late + (0.5 * halfDay);
        return roundTwoDecimals((effective * 100.0) / denominator);
    }

    private double roundTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private long safeLong(Long v) {
        return v != null ? v : 0L;
    }

    private String resolveBusinessTimezone() {
        return attendancePolicyRepository.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)
            .map(AttendancePolicy::getTimezone)
            .orElse("Asia/Kolkata");
    }

    private LocalDate currentBusinessDate() {
        return OffsetDateTime.now(clock).atZoneSameInstant(ZoneId.of(resolveBusinessTimezone())).toLocalDate();
    }

    private User requireUser(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return principal.getUser();
    }

    private Employee requireCurrentEmployee(User user) {
        return employeeRepository.findWithDetailsByUser_Id(user.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No employee record is linked to your account."));
    }

    private boolean isAdmin(Role role) {
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
    }

    private record StatusCounts(long present, long late, long halfDay, long absent, long onLeave) {}
}
