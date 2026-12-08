package com.hrmspro.modules.team.service;

import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.team.dto.MyTeamDtos;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MyTeamService {

    private static final DateTimeFormatter CELEBRATION_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH);

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AttendanceProperties attendanceProperties;
    private final Clock clock;

    public MyTeamService(
        EmployeeRepository employeeRepository,
        DepartmentRepository departmentRepository,
        AttendanceRecordRepository attendanceRepository,
        LeaveRequestRepository leaveRequestRepository,
        AttendanceProperties attendanceProperties,
        Clock clock
    ) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.attendanceProperties = attendanceProperties;
        this.clock = clock;
    }

    public List<MyTeamDtos.TeamMemberItem> listTeamMembers(
        String search,
        EmploymentStatus employmentStatus,
        UUID departmentId,
        Boolean directOnly,
        AuthUserPrincipal principal
    ) {
        TeamGraph graph = buildAuthorizedTeamGraph(principal);
        LocalDate today = businessToday();

        Map<UUID, AttendanceStatus> todayStatusByEmp = loadTodayStatusMap(graph.allTeamIds(), today);
        String q = search != null && !search.isBlank() ? search.trim().toLowerCase(Locale.ROOT) : null;
        boolean onlyDirect = Boolean.TRUE.equals(directOnly);

        return graph.teamMembers().stream()
            .filter(e -> !onlyDirect || graph.directIds().contains(e.getId()))
            .filter(e -> employmentStatus == null || e.getEmploymentStatus() == employmentStatus)
            .filter(e -> departmentId == null || (e.getDepartment() != null && departmentId.equals(e.getDepartment().getId())))
            .filter(e -> q == null
                || (e.getFirstName() + " " + e.getLastName()).toLowerCase(Locale.ROOT).contains(q)
                || e.getEmployeeCode().toLowerCase(Locale.ROOT).contains(q)
                || (e.getDesignation() != null && e.getDesignation().toLowerCase(Locale.ROOT).contains(q)))
            .sorted(Comparator.comparing(Employee::getFirstName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Employee::getLastName, String.CASE_INSENSITIVE_ORDER))
            .map(e -> {
                AttendanceStatus st = todayStatusByEmp.get(e.getId());
                return new MyTeamDtos.TeamMemberItem(
                    e.getId(),
                    e.getEmployeeCode(),
                    (e.getFirstName() + " " + e.getLastName()).trim(),
                    e.getDesignation(),
                    e.getDepartment() != null ? e.getDepartment().getId() : null,
                    e.getDepartment() != null ? e.getDepartment().getDepartmentName() : "Unassigned",
                    e.getEmail(),
                    e.getPhoneNumber(),
                    e.getWorkLocation(),
                    e.getEmploymentType(),
                    e.getEmploymentStatus(),
                    e.getDateOfJoining(),
                    e.getReportingManager() != null ? e.getReportingManager().getId() : null,
                    e.getReportingManager() != null
                        ? (e.getReportingManager().getFirstName() + " " + e.getReportingManager().getLastName()).trim()
                        : null,
                    graph.directIds().contains(e.getId()),
                    graph.childrenByManager().getOrDefault(e.getId(), List.of()).size(),
                    st != null ? st.name() : "NOT_CHECKED_IN"
                );
            })
            .toList();
    }

    public MyTeamDtos.TeamHierarchyResponse getTeamHierarchy(AuthUserPrincipal principal) {
        TeamGraph graph = buildAuthorizedTeamGraph(principal);
        Employee rootEmp = graph.viewerEmployee();
        if (rootEmp == null) {
            return new MyTeamDtos.TeamHierarchyResponse(null, 0, 0, false);
        }

        Set<UUID> visited = new HashSet<>();
        CycleTracker tracker = new CycleTracker();
        MyTeamDtos.HierarchyNode rootNode = buildHierarchyNode(rootEmp, graph, 0, visited, tracker);
        return new MyTeamDtos.TeamHierarchyResponse(rootNode, visited.size(), tracker.maxDepth, tracker.cycleDetected);
    }

    public void validateNoCircularReporting(UUID employeeId, UUID proposedManagerId) {
        if (employeeId != null && employeeId.equals(proposedManagerId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "An employee cannot report to themselves.");
        }
        if (employeeId == null || proposedManagerId == null) {
            return;
        }
        List<Employee> all = employeeRepository.findAllWithDetails();
        Map<UUID, Employee> byId = new HashMap<>();
        for (Employee e : all) {
            byId.put(e.getId(), e);
        }

        Set<UUID> seen = new HashSet<>();
        UUID cursor = proposedManagerId;
        while (cursor != null) {
            if (cursor.equals(employeeId)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Circular reporting relationship detected.");
            }
            if (!seen.add(cursor)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Existing hierarchy cycle prevents manager assignment.");
            }
            Employee emp = byId.get(cursor);
            cursor = (emp != null && emp.getReportingManager() != null) ? emp.getReportingManager().getId() : null;
        }
    }

    public MyTeamDtos.TeamSummaryResponse getTeamSummary(AuthUserPrincipal principal) {
        TeamGraph graph = buildAuthorizedTeamGraph(principal);
        LocalDate today = businessToday();
        Set<UUID> teamIds = graph.allTeamIds();

        long total = graph.teamMembers().size();
        long direct = graph.directIds().size();
        long active = graph.teamMembers().stream().filter(e -> e.getEmploymentStatus() == EmploymentStatus.ACTIVE).count();

        Map<UUID, AttendanceStatus> todayMap = loadTodayStatusMap(teamIds, today);
        long present = 0;
        long late = 0;
        long halfDay = 0;
        long absent = 0;
        long onLeave = 0;
        for (AttendanceStatus st : todayMap.values()) {
            switch (st) {
                case PRESENT -> present++;
                case LATE -> late++;
                case HALF_DAY -> halfDay++;
                case ABSENT -> absent++;
                case ON_LEAVE -> onLeave++;
                case HOLIDAY, WEEKLY_OFF -> {
                }
            }
        }
        long approvedLeaveToday = teamIds.isEmpty()
            ? 0L
            : leaveRequestRepository.countDistinctEmployeesOnApprovedLeaveForEmployees(teamIds, today);
        onLeave = Math.max(onLeave, approvedLeaveToday);

        long checkedInTotal = present + late + halfDay + absent + onLeave;
        long notCheckedIn = Math.max(0L, active - checkedInTotal);

        long pendingLeaves = teamIds.isEmpty()
            ? 0L
            : leaveRequestRepository.countByEmployee_IdInAndStatus(teamIds, LeaveStatus.PENDING);

        List<MyTeamDtos.TeamCelebrationItem> celebrations = computeUpcomingCelebrations(graph.teamMembers(), today, 30);

        return new MyTeamDtos.TeamSummaryResponse(
            today,
            total,
            direct,
            active,
            present,
            late,
            halfDay,
            absent,
            onLeave,
            notCheckedIn,
            pendingLeaves,
            celebrations
        );
    }

    public MyTeamDtos.TeamAttendanceResponse getTeamAttendance(
        LocalDate startDate,
        LocalDate endDate,
        AuthUserPrincipal principal
    ) {
        TeamGraph graph = buildAuthorizedTeamGraph(principal);
        LocalDate today = businessToday();
        LocalDate resolvedEnd = endDate != null ? endDate : today;
        LocalDate resolvedStart = startDate != null ? startDate : resolvedEnd.minusDays(13);
        if (resolvedStart.isAfter(resolvedEnd)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate.");
        }

        Set<UUID> teamIds = graph.allTeamIds();
        List<AttendanceRecord> todayRecs = teamIds.isEmpty()
            ? List.of()
            : attendanceRepository.findByEmployee_IdInAndAttendanceDateBetween(teamIds, today, today);
        Map<UUID, AttendanceRecord> todayByEmp = new HashMap<>();
        todayRecs.forEach(r -> todayByEmp.put(r.getEmployee().getId(), r));

        List<MyTeamDtos.TeamMemberAttendanceToday> roster = graph.teamMembers().stream()
            .filter(e -> e.getEmploymentStatus() == EmploymentStatus.ACTIVE || e.getEmploymentStatus() == EmploymentStatus.ON_LEAVE)
            .sorted(Comparator.comparing(Employee::getFirstName, String.CASE_INSENSITIVE_ORDER))
            .map(e -> {
                AttendanceRecord r = todayByEmp.get(e.getId());
                return new MyTeamDtos.TeamMemberAttendanceToday(
                    e.getId(),
                    e.getEmployeeCode(),
                    (e.getFirstName() + " " + e.getLastName()).trim(),
                    e.getDesignation(),
                    e.getDepartment() != null ? e.getDepartment().getDepartmentName() : "Unassigned",
                    r != null ? r.getStatus() : null,
                    r != null && r.getCheckInTime() != null ? r.getCheckInTime().toString() : null,
                    r != null && r.getCheckOutTime() != null ? r.getCheckOutTime().toString() : null,
                    r != null ? r.getTotalWorkingMinutes() : null,
                    r != null ? r.getLateMinutes() : null
                );
            })
            .toList();

        List<AttendanceRecord> rangeRecs = teamIds.isEmpty()
            ? List.of()
            : attendanceRepository.findByEmployee_IdInAndAttendanceDateBetween(teamIds, resolvedStart, resolvedEnd);

        long present = 0;
        long late = 0;
        long halfDay = 0;
        long absent = 0;
        long totalMinutes = 0;
        Map<LocalDate, List<AttendanceRecord>> byDate = new TreeMap<>();
        for (AttendanceRecord r : rangeRecs) {
            byDate.computeIfAbsent(r.getAttendanceDate(), k -> new ArrayList<>()).add(r);
            if (r.getTotalWorkingMinutes() != null) totalMinutes += r.getTotalWorkingMinutes();
            switch (r.getStatus()) {
                case PRESENT -> present++;
                case LATE -> late++;
                case HALF_DAY -> halfDay++;
                case ABSENT -> absent++;
                default -> {
                }
            }
        }
        long countable = present + late + halfDay + absent;
        long worked = present + late + halfDay;
        double rate = countable > 0 ? round2(((present + late + 0.5 * halfDay) * 100.0) / countable) : 0.0;
        double avgHours = worked > 0 ? round2((totalMinutes / 60.0) / worked) : 0.0;

        List<MyTeamDtos.TeamDailyAttendancePoint> daily = byDate.entrySet().stream()
            .map(e -> toDailyPoint(e.getKey(), e.getValue()))
            .toList();

        return new MyTeamDtos.TeamAttendanceResponse(resolvedStart, resolvedEnd, rate, avgHours, roster, daily);
    }

    public MyTeamDtos.TeamLeaveResponse getTeamLeaves(
        LocalDate startDate,
        LocalDate endDate,
        AuthUserPrincipal principal
    ) {
        TeamGraph graph = buildAuthorizedTeamGraph(principal);
        LocalDate today = businessToday();
        LocalDate resolvedStart = startDate != null ? startDate : today.withDayOfMonth(1);
        LocalDate resolvedEnd = endDate != null ? endDate : today.plusDays(30);
        if (resolvedStart.isAfter(resolvedEnd)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate.");
        }

        Set<UUID> teamIds = graph.allTeamIds();
        if (teamIds.isEmpty()) {
            return new MyTeamDtos.TeamLeaveResponse(resolvedStart, resolvedEnd, 0, 0, List.of(), List.of());
        }

        Specification<LeaveRequest> pendingSpec = (root, q, cb) -> cb.and(
            root.get("employee").get("id").in(teamIds),
            cb.equal(root.get("status"), LeaveStatus.PENDING)
        );
        List<MyTeamDtos.TeamLeaveItem> pendingItems = leaveRequestRepository
            .findAll(pendingSpec, Sort.by(Sort.Direction.ASC, "startDate"))
            .stream()
            .map(this::toTeamLeaveItem)
            .toList();

        Specification<LeaveRequest> calSpec = (root, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(root.get("employee").get("id").in(teamIds));
            p.add(root.get("status").in(List.of(LeaveStatus.APPROVED, LeaveStatus.PENDING)));
            p.add(cb.lessThanOrEqualTo(root.get("startDate"), resolvedEnd));
            p.add(cb.greaterThanOrEqualTo(root.get("endDate"), resolvedStart));
            return cb.and(p.toArray(new Predicate[0]));
        };
        List<MyTeamDtos.TeamLeaveItem> calItems = leaveRequestRepository
            .findAll(calSpec, Sort.by(Sort.Direction.ASC, "startDate"))
            .stream()
            .map(this::toTeamLeaveItem)
            .toList();

        long approvedInWin = calItems.stream().filter(i -> i.status() == LeaveStatus.APPROVED).count();

        return new MyTeamDtos.TeamLeaveResponse(
            resolvedStart,
            resolvedEnd,
            pendingItems.size(),
            approvedInWin,
            pendingItems,
            calItems
        );
    }

    private TeamGraph buildAuthorizedTeamGraph(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        User actor = principal.getUser();
        if (actor.getRole() != Role.SENIOR_MANAGER
            && actor.getRole() != Role.HR_ADMIN
            && actor.getRole() != Role.SUPER_ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Team workspace access requires manager or administrator privileges.");
        }

        List<Employee> allEmployees = employeeRepository.findAllWithDetails();
        Map<UUID, Employee> byId = new LinkedHashMap<>();
        Map<UUID, List<Employee>> childrenMap = new HashMap<>();
        Employee viewerEmp = null;

        for (Employee e : allEmployees) {
            byId.put(e.getId(), e);
            if (e.getUser() != null && e.getUser().getId().equals(actor.getId())) {
                viewerEmp = e;
            }
            if (e.getReportingManager() != null) {
                childrenMap.computeIfAbsent(e.getReportingManager().getId(), k -> new ArrayList<>()).add(e);
            }
        }

        Set<UUID> directIds = new LinkedHashSet<>();
        Set<UUID> allTeamIds = new LinkedHashSet<>();
        Deque<UUID> queue = new ArrayDeque<>();

        if (viewerEmp != null) {
            for (Employee direct : childrenMap.getOrDefault(viewerEmp.getId(), List.of())) {
                if (directIds.add(direct.getId()) && allTeamIds.add(direct.getId())) {
                    queue.add(direct.getId());
                }
            }
        }

        List<Department> headedDepts = departmentRepository.findByDepartmentHead_Id(actor.getId());
        Set<UUID> headedDeptIds = new HashSet<>();
        headedDepts.forEach(d -> headedDeptIds.add(d.getId()));
        for (Employee e : allEmployees) {
            if (e.getDepartment() != null && headedDeptIds.contains(e.getDepartment().getId())
                && (viewerEmp == null || !e.getId().equals(viewerEmp.getId()))) {
                if (directIds.add(e.getId()) && allTeamIds.add(e.getId())) {
                    queue.add(e.getId());
                }
            }
        }

        // BFS with cycle guard for transitive reports
        while (!queue.isEmpty()) {
            UUID mgrId = queue.poll();
            for (Employee child : childrenMap.getOrDefault(mgrId, List.of())) {
                if (viewerEmp != null && child.getId().equals(viewerEmp.getId())) {
                    continue;
                }
                if (allTeamIds.add(child.getId())) {
                    queue.add(child.getId());
                }
            }
        }

        List<Employee> teamMembers = allTeamIds.stream().map(byId::get).filter(java.util.Objects::nonNull).toList();
        return new TeamGraph(viewerEmp, directIds, allTeamIds, teamMembers, childrenMap);
    }

    private MyTeamDtos.HierarchyNode buildHierarchyNode(
        Employee current,
        TeamGraph graph,
        int depth,
        Set<UUID> visited,
        CycleTracker tracker
    ) {
        visited.add(current.getId());
        tracker.maxDepth = Math.max(tracker.maxDepth, depth);
        List<MyTeamDtos.HierarchyNode> childNodes = new ArrayList<>();

        List<Employee> rawChildren = graph.childrenByManager().getOrDefault(current.getId(), List.of()).stream()
            .sorted(Comparator.comparing(Employee::getFirstName, String.CASE_INSENSITIVE_ORDER))
            .toList();

        for (Employee child : rawChildren) {
            if (visited.contains(child.getId())) {
                tracker.cycleDetected = true;
                continue;
            }
            childNodes.add(buildHierarchyNode(child, graph, depth + 1, visited, tracker));
        }

        return new MyTeamDtos.HierarchyNode(
            current.getId(),
            current.getEmployeeCode(),
            (current.getFirstName() + " " + current.getLastName()).trim(),
            current.getDesignation(),
            current.getDepartment() != null ? current.getDepartment().getDepartmentName() : "Unassigned",
            current.getEmploymentStatus(),
            depth,
            childNodes
        );
    }

    private Map<UUID, AttendanceStatus> loadTodayStatusMap(Set<UUID> teamIds, LocalDate today) {
        if (teamIds.isEmpty()) return Map.of();
        Map<UUID, AttendanceStatus> map = new HashMap<>();
        for (AttendanceRecord r : attendanceRepository.findByEmployee_IdInAndAttendanceDateBetween(teamIds, today, today)) {
            map.put(r.getEmployee().getId(), r.getStatus());
        }
        return map;
    }

    private List<MyTeamDtos.TeamCelebrationItem> computeUpcomingCelebrations(
        List<Employee> members,
        LocalDate today,
        int windowDays
    ) {
        LocalDate end = today.plusDays(windowDays);
        List<MyTeamDtos.TeamCelebrationItem> list = new ArrayList<>();
        for (Employee e : members) {
            if (e.getEmploymentStatus() == EmploymentStatus.TERMINATED || e.getEmploymentStatus() == EmploymentStatus.INACTIVE) {
                continue;
            }
            String fullName = (e.getFirstName() + " " + e.getLastName()).trim();
            String dept = e.getDepartment() != null ? e.getDepartment().getDepartmentName() : "Unassigned";

            if (e.getDateOfBirth() != null) {
                LocalDate nextBday = nextAnnualOccurrence(e.getDateOfBirth(), today);
                if (!nextBday.isBefore(today) && !nextBday.isAfter(end)) {
                    list.add(new MyTeamDtos.TeamCelebrationItem(
                        e.getId(), e.getEmployeeCode(), fullName, dept,
                        "BIRTHDAY", nextBday.format(CELEBRATION_FMT), nextBday, null
                    ));
                }
            }
            if (e.getDateOfJoining() != null) {
                LocalDate nextAnniv = nextAnnualOccurrence(e.getDateOfJoining(), today);
                int years = nextAnniv.getYear() - e.getDateOfJoining().getYear();
                if (years > 0 && !nextAnniv.isBefore(today) && !nextAnniv.isAfter(end)) {
                    list.add(new MyTeamDtos.TeamCelebrationItem(
                        e.getId(), e.getEmployeeCode(), fullName, dept,
                        "WORK_ANNIVERSARY", nextAnniv.format(CELEBRATION_FMT), nextAnniv, years
                    ));
                }
            }
        }
        list.sort(Comparator.comparing(MyTeamDtos.TeamCelebrationItem::upcomingDate));
        return list;
    }

    private static LocalDate nextAnnualOccurrence(LocalDate eventDate, LocalDate today) {
        MonthDay md = MonthDay.from(eventDate);
        LocalDate candidate = safeDate(today.getYear(), md);
        if (candidate.isBefore(today)) {
            candidate = safeDate(today.getYear() + 1, md);
        }
        return candidate;
    }

    private static LocalDate safeDate(int year, MonthDay md) {
        try {
            return md.atYear(year);
        } catch (java.time.DateTimeException ex) {
            return LocalDate.of(year, 2, 28);
        }
    }

    private MyTeamDtos.TeamDailyAttendancePoint toDailyPoint(LocalDate date, List<AttendanceRecord> recs) {
        long p = 0, l = 0, h = 0, a = 0, ol = 0;
        for (AttendanceRecord r : recs) {
            switch (r.getStatus()) {
                case PRESENT -> p++;
                case LATE -> l++;
                case HALF_DAY -> h++;
                case ABSENT -> a++;
                case ON_LEAVE -> ol++;
                default -> {
                }
            }
        }
        long countable = p + l + h + a;
        double rate = countable > 0 ? round2(((p + l + 0.5 * h) * 100.0) / countable) : 0.0;
        return new MyTeamDtos.TeamDailyAttendancePoint(date, p, l, h, a, ol, rate);
    }

    private MyTeamDtos.TeamLeaveItem toTeamLeaveItem(LeaveRequest lr) {
        return new MyTeamDtos.TeamLeaveItem(
            lr.getId(),
            lr.getEmployee().getId(),
            lr.getEmployee().getEmployeeCode(),
            (lr.getEmployee().getFirstName() + " " + lr.getEmployee().getLastName()).trim(),
            lr.getEmployee().getDepartment() != null ? lr.getEmployee().getDepartment().getDepartmentName() : "Unassigned",
            lr.getLeaveType().getName(),
            lr.getStartDate(),
            lr.getEndDate(),
            lr.getTotalDays(),
            lr.isHalfDay(),
            lr.getStatus(),
            lr.getReason()
        );
    }

    private LocalDate businessToday() {
        return LocalDate.now(clock.withZone(ZoneId.of(attendanceProperties.getTimezone())));
    }

    private static double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static final class CycleTracker {
        int maxDepth;
        boolean cycleDetected;
    }

    private record TeamGraph(
        Employee viewerEmployee,
        Set<UUID> directIds,
        Set<UUID> allTeamIds,
        List<Employee> teamMembers,
        Map<UUID, List<Employee>> childrenByManager
    ) {
    }
}
