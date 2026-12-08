package com.hrmspro.modules.reports.service;

import static com.hrmspro.modules.reports.service.ReportCalculationSupport.bucketKey;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.money;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.pct;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.periodDelta;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.round2;
import static com.hrmspro.modules.reports.service.ReportCalculationSupport.toLabelCounts;

import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.domain.LeaveBalance;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.repository.LeaveBalanceRepository;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.reports.domain.ReportGranularity;
import com.hrmspro.modules.reports.dto.ExecutiveReportDtos;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ExecutiveCoreHrReportService {

    static final String WORKFORCE_DEF =
        "Attrition Rate = (Employees with dateOfExit in [startDate, endDate] / Average Headcount in period) * 100, where Average Headcount = (Start Headcount + End Headcount) / 2. Returns 0.0 when no exits or zero headcount.";

    static final String ATTENDANCE_DEF =
        "Attendance Rate = ((PRESENT + LATE + 0.5 * HALF_DAY) / (PRESENT + LATE + HALF_DAY + ABSENT)) * 100. Sanctioned ON_LEAVE, HOLIDAY, and WEEKLY_OFF records are excluded from denominator; Punctuality = PRESENT / (PRESENT + LATE + HALF_DAY).";

    static final String LEAVE_DEF =
        "Leave Utilization = (Balance Used Days / Balance Allocated Days) * 100 for balanceYear = endDate.year. Approval Rate = Approved / (Approved + Rejected) * 100.";

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;

    public ExecutiveCoreHrReportService(
        EmployeeRepository employeeRepository,
        DepartmentRepository departmentRepository,
        AttendanceRecordRepository attendanceRepository,
        LeaveRequestRepository leaveRequestRepository,
        LeaveBalanceRepository leaveBalanceRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
    }

    public ExecutiveReportDtos.WorkforceReportResponse buildWorkforceReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity
    ) {
        List<Employee> scoped = loadScopedEmployees(ctx);

        long active = 0;
        long inactive = 0;
        long onLeave = 0;
        long terminated = 0;
        long joinedInPeriod = 0;
        long joinedInPrevPeriod = 0;
        long exitedInPeriod = 0;
        long startHeadcount = 0;
        long endHeadcount = 0;

        Map<String, Long> statusCounts = new LinkedHashMap<>();
        for (EmploymentStatus s : EmploymentStatus.values()) {
            statusCounts.put(s.name(), 0L);
        }
        Map<String, Long> typeCounts = new LinkedHashMap<>();
        for (EmploymentType t : EmploymentType.values()) {
            typeCounts.put(t.name(), 0L);
        }

        Map<String, long[]> trendBuckets = new TreeMap<>();
        Map<UUID, WorkforceDeptAcc> deptMap = new LinkedHashMap<>();

        for (Employee e : scoped) {
            statusCounts.merge(e.getEmploymentStatus().name(), 1L, Long::sum);
            typeCounts.merge(e.getEmploymentType().name(), 1L, Long::sum);
            switch (e.getEmploymentStatus()) {
                case ACTIVE -> active++;
                case INACTIVE -> inactive++;
                case ON_LEAVE -> onLeave++;
                case TERMINATED -> terminated++;
            }

            LocalDate doj = e.getDateOfJoining();
            LocalDate exit = e.getDateOfExit();
            if (doj != null && !doj.isAfter(win.start()) && (exit == null || !exit.isBefore(win.start()))) {
                startHeadcount++;
            }
            if (doj != null && !doj.isAfter(win.end()) && (exit == null || exit.isAfter(win.end()))) {
                endHeadcount++;
            }
            if (doj != null && !doj.isBefore(win.start()) && !doj.isAfter(win.end())) {
                joinedInPeriod++;
                trendBuckets.computeIfAbsent(bucketKey(doj, granularity), k -> new long[2])[0]++;
            }
            if (doj != null && !doj.isBefore(win.prevStart()) && !doj.isAfter(win.prevEnd())) {
                joinedInPrevPeriod++;
            }
            if (exit != null && !exit.isBefore(win.start()) && !exit.isAfter(win.end())) {
                exitedInPeriod++;
                trendBuckets.computeIfAbsent(bucketKey(exit, granularity), k -> new long[2])[1]++;
            }

            UUID dId = e.getDepartment() != null ? e.getDepartment().getId() : null;
            String dCode = e.getDepartment() != null ? e.getDepartment().getDepartmentCode() : "UNASSIGNED";
            String dName = e.getDepartment() != null ? e.getDepartment().getDepartmentName() : "Unassigned";
            deptMap.computeIfAbsent(dId, k -> new WorkforceDeptAcc(dId, dCode, dName)).add(e);
        }

        double avgHeadcount = round2((startHeadcount + endHeadcount) / 2.0);
        double attritionRate = avgHeadcount > 0.0 ? round2((exitedInPeriod * 100.0) / avgHeadcount) : 0.0;

        long runningHeadcount = startHeadcount;
        List<ExecutiveReportDtos.WorkforceTrendPoint> trend = new ArrayList<>();
        for (Map.Entry<String, long[]> entry : trendBuckets.entrySet()) {
            long joined = entry.getValue()[0];
            long exited = entry.getValue()[1];
            runningHeadcount = Math.max(0L, runningHeadcount + joined - exited);
            trend.add(new ExecutiveReportDtos.WorkforceTrendPoint(entry.getKey(), joined, exited, runningHeadcount));
        }

        List<ExecutiveReportDtos.WorkforceDepartmentRow> deptRows = deptMap.values().stream()
            .map(WorkforceDeptAcc::toDto)
            .sorted(Comparator.comparingLong(ExecutiveReportDtos.WorkforceDepartmentRow::totalCount).reversed())
            .toList();

        return new ExecutiveReportDtos.WorkforceReportResponse(
            ctx.mode(),
            win.start(),
            win.end(),
            granularity,
            scoped.size(),
            active,
            inactive,
            onLeave,
            terminated,
            joinedInPeriod,
            exitedInPeriod,
            attritionRate,
            avgHeadcount,
            WORKFORCE_DEF,
            toLabelCounts(statusCounts, scoped.size()),
            toLabelCounts(typeCounts, scoped.size()),
            trend,
            deptRows,
            periodDelta(win.prevStart(), win.prevEnd(), joinedInPeriod, joinedInPrevPeriod)
        );
    }

    public ExecutiveReportDtos.DepartmentReportResponse buildDepartmentReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity
    ) {
        List<Department> allDepts = departmentRepository.findAll().stream()
            .filter(d -> ctx.matchesDepartmentId(d.getId()))
            .sorted(Comparator.comparing(Department::getDepartmentName, String.CASE_INSENSITIVE_ORDER))
            .toList();

        List<Employee> scopedEmployees = loadScopedEmployees(ctx);
        long totalEmps = scopedEmployees.size();

        Map<UUID, DeptStatsAcc> statsByDept = new LinkedHashMap<>();
        for (Department d : allDepts) {
            statsByDept.put(d.getId(), new DeptStatsAcc(d));
        }

        Map<String, Map<String, Long>> growthBuckets = new TreeMap<>();
        for (Employee e : scopedEmployees) {
            if (e.getDepartment() == null) {
                continue;
            }
            DeptStatsAcc acc = statsByDept.get(e.getDepartment().getId());
            if (acc != null) {
                boolean joined = e.getDateOfJoining() != null
                    && !e.getDateOfJoining().isBefore(win.start())
                    && !e.getDateOfJoining().isAfter(win.end());
                acc.add(e, joined);
                if (joined) {
                    String bKey = bucketKey(e.getDateOfJoining(), granularity);
                    growthBuckets.computeIfAbsent(bKey, k -> new TreeMap<>())
                        .merge(e.getDepartment().getDepartmentName(), 1L, Long::sum);
                }
            }
        }

        long activeDepts = allDepts.stream().filter(d -> d.getStatus() == DepartmentStatus.ACTIVE).count();
        long inactiveDepts = allDepts.size() - activeDepts;

        List<ExecutiveReportDtos.DepartmentSummaryRow> rows = statsByDept.values().stream()
            .map(a -> a.toDto(totalEmps))
            .sorted(Comparator.comparingLong(ExecutiveReportDtos.DepartmentSummaryRow::totalEmployees).reversed())
            .toList();

        List<ExecutiveReportDtos.DepartmentGrowthPoint> growth = new ArrayList<>();
        for (var p : growthBuckets.entrySet()) {
            for (var d : p.getValue().entrySet()) {
                growth.add(new ExecutiveReportDtos.DepartmentGrowthPoint(p.getKey(), d.getKey(), d.getValue()));
            }
        }

        return new ExecutiveReportDtos.DepartmentReportResponse(
            ctx.mode(),
            win.start(),
            win.end(),
            granularity,
            allDepts.size(),
            activeDepts,
            inactiveDepts,
            totalEmps,
            "Headcount Share % = (Department Employees / Total Scoped Employees) * 100. Growth trend counts employees joining within each bucket.",
            rows,
            growth
        );
    }

    public ExecutiveReportDtos.AttendanceReportAnalyticsResponse buildAttendanceReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity
    ) {
        List<AttendanceRecord> currentRecords = loadScopedAttendance(ctx, win.start(), win.end());
        List<AttendanceRecord> prevRecords = loadScopedAttendance(ctx, win.prevStart(), win.prevEnd());

        AttendanceMetrics cur = summarizeAttendance(currentRecords);
        AttendanceMetrics prev = summarizeAttendance(prevRecords);

        Map<String, Long> statusMap = new LinkedHashMap<>();
        statusMap.put("PRESENT", cur.present);
        statusMap.put("LATE", cur.late);
        statusMap.put("HALF_DAY", cur.halfDay);
        statusMap.put("ABSENT", cur.absent);
        statusMap.put("ON_LEAVE", cur.onLeave);

        Map<String, List<AttendanceRecord>> byBucket = new TreeMap<>();
        Map<String, List<AttendanceRecord>> byDept = new TreeMap<>();
        for (AttendanceRecord r : currentRecords) {
            byBucket.computeIfAbsent(bucketKey(r.getAttendanceDate(), granularity), k -> new ArrayList<>()).add(r);
            String deptName = r.getEmployee().getDepartment() != null
                ? r.getEmployee().getDepartment().getDepartmentName()
                : "Unassigned";
            byDept.computeIfAbsent(deptName, k -> new ArrayList<>()).add(r);
        }

        List<ExecutiveReportDtos.AttendanceTrendPoint> trend = byBucket.entrySet().stream()
            .map(e -> {
                AttendanceMetrics m = summarizeAttendance(e.getValue());
                return new ExecutiveReportDtos.AttendanceTrendPoint(
                    e.getKey(), m.present, m.late, m.halfDay, m.absent, m.onLeave, m.totalHours, m.attendanceRate
                );
            })
            .toList();

        List<ExecutiveReportDtos.AttendanceDepartmentRow> deptRows = byDept.entrySet().stream()
            .map(e -> {
                AttendanceMetrics m = summarizeAttendance(e.getValue());
                return new ExecutiveReportDtos.AttendanceDepartmentRow(
                    e.getKey(), m.totalRecords, m.countableDays, m.present, m.late, m.halfDay,
                    m.absent, m.onLeave, m.totalHours, m.avgHoursPerShift, m.attendanceRate
                );
            })
            .sorted(Comparator.comparingDouble(ExecutiveReportDtos.AttendanceDepartmentRow::attendanceRatePercentage).reversed())
            .toList();

        return new ExecutiveReportDtos.AttendanceReportAnalyticsResponse(
            ctx.mode(),
            win.start(),
            win.end(),
            granularity,
            cur.totalRecords,
            cur.countableDays,
            cur.present,
            cur.late,
            cur.halfDay,
            cur.absent,
            cur.onLeave,
            cur.totalHours,
            cur.avgHoursPerShift,
            cur.attendanceRate,
            cur.punctualityRate,
            ATTENDANCE_DEF,
            toLabelCounts(statusMap, cur.totalRecords),
            trend,
            deptRows,
            periodDelta(win.prevStart(), win.prevEnd(), cur.attendanceRate, prev.attendanceRate)
        );
    }

    public ExecutiveReportDtos.LeaveReportResponse buildLeaveReport(
        ExecutiveReportScopeService.ScopeContext ctx,
        ReportCalculationSupport.DateWindow win,
        ReportGranularity granularity
    ) {
        List<LeaveRequest> currentReqs = loadScopedLeaves(ctx, win.start(), win.end());
        List<LeaveRequest> prevReqs = loadScopedLeaves(ctx, win.prevStart(), win.prevEnd());

        int balanceYear = win.end().getYear();
        List<LeaveBalance> balances = loadScopedBalances(ctx, balanceYear);

        long approved = 0;
        long rejected = 0;
        long pending = 0;
        long cancelled = 0;
        BigDecimal approvedDays = BigDecimal.ZERO;

        Map<String, LeaveTypeAcc> byType = new LinkedHashMap<>();
        Map<String, Long[]> trendBuckets = new TreeMap<>();
        Map<String, BigDecimal> trendApprovedDays = new TreeMap<>();

        for (LeaveRequest lr : currentReqs) {
            String code = lr.getLeaveType().getCode();
            LeaveTypeAcc acc = byType.computeIfAbsent(code,
                k -> new LeaveTypeAcc(code, lr.getLeaveType().getName(), lr.getLeaveType().isPaid()));
            acc.requests++;

            String bKey = bucketKey(lr.getStartDate(), granularity);
            Long[] counts = trendBuckets.computeIfAbsent(bKey, k -> new Long[]{0L, 0L, 0L, 0L});
            counts[0]++;

            BigDecimal days = lr.getTotalDays() != null ? lr.getTotalDays() : BigDecimal.ZERO;
            switch (lr.getStatus()) {
                case APPROVED -> {
                    approved++;
                    counts[1]++;
                    approvedDays = approvedDays.add(days);
                    acc.approved++;
                    acc.approvedDays = acc.approvedDays.add(days);
                    trendApprovedDays.merge(bKey, days, BigDecimal::add);
                }
                case REJECTED -> {
                    rejected++;
                    counts[2]++;
                }
                case PENDING -> {
                    pending++;
                    counts[3]++;
                }
                case CANCELLED -> cancelled++;
            }
        }

        BigDecimal totalAlloc = BigDecimal.ZERO;
        BigDecimal totalUsed = BigDecimal.ZERO;
        BigDecimal totalRem = BigDecimal.ZERO;
        for (LeaveBalance b : balances) {
            String code = b.getLeaveType().getCode();
            LeaveTypeAcc acc = byType.computeIfAbsent(code,
                k -> new LeaveTypeAcc(code, b.getLeaveType().getName(), b.getLeaveType().isPaid()));
            BigDecimal alloc = moneyOrOneScale(b.getAllocatedDays());
            BigDecimal used = moneyOrOneScale(b.getUsedDays());
            BigDecimal pend = moneyOrOneScale(b.getPendingDays());
            BigDecimal rem = moneyOrOneScale(b.getRemainingDays());

            acc.allocated = acc.allocated.add(alloc);
            acc.used = acc.used.add(used);
            acc.pendingBal = acc.pendingBal.add(pend);
            acc.remaining = acc.remaining.add(rem);

            totalAlloc = totalAlloc.add(alloc);
            totalUsed = totalUsed.add(used);
            totalRem = totalRem.add(rem);
        }

        double prevApprovedDays = prevReqs.stream()
            .filter(lr -> lr.getStatus() == LeaveStatus.APPROVED)
            .map(lr -> lr.getTotalDays() != null ? lr.getTotalDays().doubleValue() : 0.0)
            .reduce(0.0, Double::sum);

        long totalReqs = currentReqs.size();
        Map<String, Long> statusMap = new LinkedHashMap<>();
        statusMap.put("APPROVED", approved);
        statusMap.put("PENDING", pending);
        statusMap.put("REJECTED", rejected);
        statusMap.put("CANCELLED", cancelled);

        List<ExecutiveReportDtos.LeaveTypeRow> typeRows = byType.values().stream()
            .map(LeaveTypeAcc::toDto)
            .sorted(Comparator.comparing(ExecutiveReportDtos.LeaveTypeRow::leaveTypeName))
            .toList();

        List<ExecutiveReportDtos.LeaveTrendPoint> trend = trendBuckets.entrySet().stream()
            .map(e -> new ExecutiveReportDtos.LeaveTrendPoint(
                e.getKey(),
                e.getValue()[0],
                e.getValue()[1],
                e.getValue()[2],
                e.getValue()[3],
                money(trendApprovedDays.getOrDefault(e.getKey(), BigDecimal.ZERO))
            ))
            .toList();

        return new ExecutiveReportDtos.LeaveReportResponse(
            ctx.mode(),
            win.start(),
            win.end(),
            granularity,
            balanceYear,
            totalReqs,
            approved,
            rejected,
            pending,
            cancelled,
            pct(approved, approved + rejected),
            money(approvedDays),
            money(totalAlloc),
            money(totalUsed),
            money(totalRem),
            pct(totalUsed, totalAlloc),
            LEAVE_DEF,
            typeRows,
            toLabelCounts(statusMap, totalReqs),
            trend,
            periodDelta(win.prevStart(), win.prevEnd(), approvedDays.doubleValue(), prevApprovedDays)
        );
    }

    private List<Employee> loadScopedEmployees(ExecutiveReportScopeService.ScopeContext ctx) {
        return employeeRepository.findAllWithDetails().stream()
            .filter(ctx::matchesEmployeeFilters)
            .toList();
    }

    private List<AttendanceRecord> loadScopedAttendance(
        ExecutiveReportScopeService.ScopeContext ctx,
        LocalDate start,
        LocalDate end
    ) {
        Specification<AttendanceRecord> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.between(root.get("attendanceDate"), start, end));
            if (ctx.requestedEmployeeId() != null) {
                p.add(cb.equal(root.get("employee").get("id"), ctx.requestedEmployeeId()));
            } else if (ctx.baseScopedEmployeeIds() != null) {
                if (ctx.baseScopedEmployeeIds().isEmpty()) {
                    p.add(cb.disjunction());
                } else {
                    p.add(root.get("employee").get("id").in(ctx.baseScopedEmployeeIds()));
                }
            }
            if (ctx.requestedDepartmentId() != null) {
                p.add(cb.equal(root.get("employee").get("department").get("id"), ctx.requestedDepartmentId()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return attendanceRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "attendanceDate"));
    }

    private List<LeaveRequest> loadScopedLeaves(
        ExecutiveReportScopeService.ScopeContext ctx,
        LocalDate start,
        LocalDate end
    ) {
        Specification<LeaveRequest> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.lessThanOrEqualTo(root.get("startDate"), end));
            p.add(cb.greaterThanOrEqualTo(root.get("endDate"), start));
            if (ctx.requestedEmployeeId() != null) {
                p.add(cb.equal(root.get("employee").get("id"), ctx.requestedEmployeeId()));
            } else if (ctx.baseScopedEmployeeIds() != null) {
                if (ctx.baseScopedEmployeeIds().isEmpty()) {
                    p.add(cb.disjunction());
                } else {
                    p.add(root.get("employee").get("id").in(ctx.baseScopedEmployeeIds()));
                }
            }
            if (ctx.requestedDepartmentId() != null) {
                p.add(cb.equal(root.get("employee").get("department").get("id"), ctx.requestedDepartmentId()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return leaveRequestRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "startDate"));
    }

    private List<LeaveBalance> loadScopedBalances(ExecutiveReportScopeService.ScopeContext ctx, int year) {
        Specification<LeaveBalance> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.equal(root.get("year"), year));
            if (ctx.requestedEmployeeId() != null) {
                p.add(cb.equal(root.get("employee").get("id"), ctx.requestedEmployeeId()));
            } else if (ctx.baseScopedEmployeeIds() != null) {
                if (ctx.baseScopedEmployeeIds().isEmpty()) {
                    p.add(cb.disjunction());
                } else {
                    p.add(root.get("employee").get("id").in(ctx.baseScopedEmployeeIds()));
                }
            }
            if (ctx.requestedDepartmentId() != null) {
                p.add(cb.equal(root.get("employee").get("department").get("id"), ctx.requestedDepartmentId()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return leaveBalanceRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "leaveType.name"));
    }

    private AttendanceMetrics summarizeAttendance(List<AttendanceRecord> list) {
        long present = 0;
        long late = 0;
        long halfDay = 0;
        long absent = 0;
        long onLeave = 0;
        long totalMins = 0;

        for (AttendanceRecord r : list) {
            if (r.getTotalWorkingMinutes() != null) {
                totalMins += r.getTotalWorkingMinutes();
            }
            switch (r.getStatus()) {
                case PRESENT -> present++;
                case LATE -> late++;
                case HALF_DAY -> halfDay++;
                case ABSENT -> absent++;
                case ON_LEAVE -> onLeave++;
                case HOLIDAY, WEEKLY_OFF -> {
                }
            }
        }
        long countable = present + late + halfDay + absent;
        long worked = present + late + halfDay;
        double rate = countable > 0 ? round2(((present + late + 0.5 * halfDay) * 100.0) / countable) : 0.0;
        double punctuality = worked > 0 ? round2((present * 100.0) / worked) : 0.0;
        double totalHours = round2(totalMins / 60.0);
        double avgHours = worked > 0 ? round2((totalMins / 60.0) / worked) : 0.0;
        return new AttendanceMetrics(list.size(), countable, present, late, halfDay, absent, onLeave, totalHours, avgHours, rate, punctuality);
    }

    private static BigDecimal moneyOrOneScale(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }

    private record AttendanceMetrics(
        long totalRecords,
        long countableDays,
        long present,
        long late,
        long halfDay,
        long absent,
        long onLeave,
        double totalHours,
        double avgHoursPerShift,
        double attendanceRate,
        double punctualityRate
    ) {
    }

    private static final class WorkforceDeptAcc {
        final UUID id;
        final String code;
        final String name;
        long total;
        long active;
        long onLeave;
        long inactive;
        long terminated;

        WorkforceDeptAcc(UUID id, String code, String name) {
            this.id = id;
            this.code = code;
            this.name = name;
        }

        void add(Employee e) {
            total++;
            switch (e.getEmploymentStatus()) {
                case ACTIVE -> active++;
                case ON_LEAVE -> onLeave++;
                case INACTIVE -> inactive++;
                case TERMINATED -> terminated++;
            }
        }

        ExecutiveReportDtos.WorkforceDepartmentRow toDto() {
            return new ExecutiveReportDtos.WorkforceDepartmentRow(id, code, name, total, active, onLeave, inactive, terminated);
        }
    }

    private static final class DeptStatsAcc {
        final Department dept;
        long total;
        long active;
        long onLeave;
        long inactive;
        long terminated;
        long joined;

        DeptStatsAcc(Department dept) {
            this.dept = dept;
        }

        void add(Employee e, boolean joinedInPeriod) {
            total++;
            if (joinedInPeriod) joined++;
            switch (e.getEmploymentStatus()) {
                case ACTIVE -> active++;
                case ON_LEAVE -> onLeave++;
                case INACTIVE -> inactive++;
                case TERMINATED -> terminated++;
            }
        }

        ExecutiveReportDtos.DepartmentSummaryRow toDto(long scopeTotal) {
            String head = dept.getDepartmentHead() != null
                ? dept.getDepartmentHead().getFirstName() + " " + dept.getDepartmentHead().getLastName()
                : null;
            return new ExecutiveReportDtos.DepartmentSummaryRow(
                dept.getId(),
                dept.getDepartmentCode(),
                dept.getDepartmentName(),
                dept.getStatus().name(),
                head,
                total,
                active,
                onLeave,
                inactive,
                terminated,
                joined,
                pct(total, scopeTotal)
            );
        }
    }

    private static final class LeaveTypeAcc {
        final String code;
        final String name;
        final boolean paid;
        long requests;
        long approved;
        BigDecimal approvedDays = BigDecimal.ZERO;
        BigDecimal allocated = BigDecimal.ZERO;
        BigDecimal used = BigDecimal.ZERO;
        BigDecimal pendingBal = BigDecimal.ZERO;
        BigDecimal remaining = BigDecimal.ZERO;

        LeaveTypeAcc(String code, String name, boolean paid) {
            this.code = code;
            this.name = name;
            this.paid = paid;
        }

        ExecutiveReportDtos.LeaveTypeRow toDto() {
            return new ExecutiveReportDtos.LeaveTypeRow(
                code,
                name,
                paid,
                requests,
                approved,
                money(approvedDays),
                money(allocated),
                money(used),
                money(pendingBal),
                money(remaining),
                pct(used, allocated)
            );
        }
    }
}
