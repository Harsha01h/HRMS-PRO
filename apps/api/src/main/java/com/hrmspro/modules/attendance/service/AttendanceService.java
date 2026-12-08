package com.hrmspro.modules.attendance.service;

import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.dto.AttendancePolicyRequest;
import com.hrmspro.modules.attendance.dto.AttendancePolicyResponse;
import com.hrmspro.modules.attendance.dto.AttendanceRecordResponse;
import com.hrmspro.modules.attendance.dto.AttendanceReportResponse;
import com.hrmspro.modules.attendance.dto.AttendanceReportRowResponse;
import com.hrmspro.modules.attendance.dto.AttendanceSummaryResponse;
import com.hrmspro.modules.attendance.dto.CheckInRequest;
import com.hrmspro.modules.attendance.dto.CheckOutRequest;
import com.hrmspro.modules.attendance.dto.CorrectAttendanceRequest;
import com.hrmspro.modules.attendance.dto.TodayAttendanceResponse;
import com.hrmspro.modules.attendance.mapper.AttendanceMapper;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.repository.EmployeeReportProjection;
import com.hrmspro.modules.attendance.repository.StatusAggregateProjection;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.settings.repository.HolidayRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.shared.events.AttendanceCorrectedEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import com.hrmspro.shared.security.SecurityActorResolver;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AttendanceService {

    public static final String DEFAULT_POLICY_KEY = "DEFAULT";
    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
        "attendanceDate",
        "checkInTime",
        "totalWorkingMinutes",
        "status",
        "employeeName"
    );

    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendancePolicyRepository attendancePolicyRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceProperties attendanceProperties;
    private final AttendanceMapper attendanceMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private HolidayRepository holidayRepository;

    public AttendanceService(
        AttendanceRecordRepository attendanceRecordRepository,
        AttendancePolicyRepository attendancePolicyRepository,
        EmployeeRepository employeeRepository,
        AttendanceProperties attendanceProperties,
        AttendanceMapper attendanceMapper,
        ApplicationEventPublisher eventPublisher,
        Clock clock
    ) {
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.attendancePolicyRepository = attendancePolicyRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceProperties = attendanceProperties;
        this.attendanceMapper = attendanceMapper;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public AttendanceRecordResponse checkIn(CheckInRequest request, AuthUserPrincipal principal) {
        Employee employee = requireCurrentEmployee(principal);
        validateEmployeeEligibility(employee);

        AttendancePolicy policy = resolveOrCreatePolicy();
        ZoneId businessZone = parseZone(policy.getTimezone());
        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate attendanceDate = now.atZoneSameInstant(businessZone).toLocalDate();

        if (holidayRepository != null) {
            holidayRepository.findFirstByHolidayDateAndArchivedFalseAndActiveTrue(attendanceDate)
                .ifPresent(holiday -> {
                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Cannot check in on configured holiday " + holiday.getName() + " (" + attendanceDate + ")."
                    );
                });
        }

        AttendanceRecord existing = attendanceRecordRepository
            .findByEmployee_IdAndAttendanceDate(employee.getId(), attendanceDate)
            .orElse(null);

        if (existing != null) {
            if (existing.isManuallyCorrected()) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Attendance for " + attendanceDate + " was manually corrected and cannot be overwritten."
                );
            }
            if (existing.getStatus() == AttendanceStatus.ON_LEAVE) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Cannot check in while attendance status is ON_LEAVE for " + attendanceDate + "."
                );
            }
            if (existing.getStatus() == AttendanceStatus.HOLIDAY) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Cannot check in on configured holiday " + attendanceDate + "."
                );
            }
            if (existing.getCheckInTime() != null) {
                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "You have already checked in for " + attendanceDate + "."
                );
            }
        }

        int lateMinutes = calculateLateMinutes(now, businessZone, policy);
        AttendanceStatus initialStatus = lateMinutes > 0 ? AttendanceStatus.LATE : AttendanceStatus.PRESENT;

        AttendanceRecord record = existing != null ? existing : new AttendanceRecord();
        record.setEmployee(employee);
        record.setAttendanceDate(attendanceDate);
        record.setCheckInTime(now);
        record.setCheckOutTime(null);
        record.setTotalWorkingMinutes(null);
        record.setLateMinutes(lateMinutes);
        record.setEarlyDepartureMinutes(0);
        record.setStatus(initialStatus);
        record.setRemarks(normalizeOptionalText(request != null ? request.remarks() : null));

        return attendanceMapper.toResponse(attendanceRecordRepository.save(record));
    }

    @Transactional
    public AttendanceRecordResponse checkOut(CheckOutRequest request, AuthUserPrincipal principal) {
        Employee employee = requireCurrentEmployee(principal);
        validateEmployeeEligibility(employee);

        AttendancePolicy policy = resolveOrCreatePolicy();
        ZoneId businessZone = parseZone(policy.getTimezone());
        OffsetDateTime now = OffsetDateTime.now(clock);
        LocalDate attendanceDate = now.atZoneSameInstant(businessZone).toLocalDate();

        if (holidayRepository != null) {
            holidayRepository.findFirstByHolidayDateAndArchivedFalseAndActiveTrue(attendanceDate)
                .ifPresent(holiday -> {
                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Cannot check in on configured holiday " + holiday.getName() + " (" + attendanceDate + ")."
                    );
                });
        }

        AttendanceRecord record = attendanceRecordRepository
            .findByEmployee_IdAndAttendanceDate(employee.getId(), attendanceDate)
            .orElseThrow(() -> new ApiException(
                HttpStatus.CONFLICT,
                "No active check-in record found for " + attendanceDate + "."
            ));

        if (record.isManuallyCorrected()) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Attendance for " + attendanceDate + " was manually corrected and cannot be overwritten."
            );
        }
        if (record.getCheckInTime() == null) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot check out without a prior check-in for " + attendanceDate + "."
            );
        }
        if (record.getCheckOutTime() != null) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "You have already checked out for " + attendanceDate + "."
            );
        }
        if (!now.isAfter(record.getCheckInTime())) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Check-out time must be later than check-in time."
            );
        }

        int workingMinutes = calculateWorkingMinutes(record.getCheckInTime(), now);
        int earlyMinutes = calculateEarlyDepartureMinutes(now, businessZone, policy);
        AttendanceStatus finalStatus = deriveStatusFromAttendance(
            workingMinutes,
            record.getLateMinutes() != null ? record.getLateMinutes() : 0,
            policy
        );

        record.setCheckOutTime(now);
        record.setTotalWorkingMinutes(workingMinutes);
        record.setEarlyDepartureMinutes(earlyMinutes);
        record.setStatus(finalStatus);

        String checkOutRemark = normalizeOptionalText(request != null ? request.remarks() : null);
        if (checkOutRemark != null) {
            if (record.getRemarks() != null && !record.getRemarks().isBlank()) {
                String combined = record.getRemarks() + " | " + checkOutRemark;
                record.setRemarks(combined.length() > 500 ? combined.substring(0, 500) : combined);
            } else {
                record.setRemarks(checkOutRemark);
            }
        }

        return attendanceMapper.toResponse(attendanceRecordRepository.save(record));
    }

    public TodayAttendanceResponse getMyToday(AuthUserPrincipal principal) {
        Employee employee = requireCurrentEmployee(principal);
        AttendancePolicy policy = resolvePolicyReadOnly();
        ZoneId businessZone = parseZone(policy.getTimezone());
        LocalDate today = OffsetDateTime.now(clock).atZoneSameInstant(businessZone).toLocalDate();

        AttendanceRecord record = attendanceRecordRepository
            .findByEmployee_IdAndAttendanceDate(employee.getId(), today)
            .orElse(null);

        boolean eligible = isEligibleForSelfAttendance(employee);
        boolean checkedIn = record != null && record.getCheckInTime() != null;
        boolean checkedOut = record != null && record.getCheckOutTime() != null;
        boolean blockedStatus = record != null && (
            record.isManuallyCorrected()
                || record.getStatus() == AttendanceStatus.ON_LEAVE
                || record.getStatus() == AttendanceStatus.HOLIDAY
        );

        boolean canCheckIn = eligible && !checkedIn && !blockedStatus;
        boolean canCheckOut = eligible && checkedIn && !checkedOut && !record.isManuallyCorrected();
        String displayStatus = record != null ? record.getStatus().name() : "NOT_CHECKED_IN";

        return new TodayAttendanceResponse(
            today,
            policy.getTimezone(),
            checkedIn,
            checkedOut,
            canCheckIn,
            canCheckOut,
            displayStatus,
            record != null ? attendanceMapper.toResponse(record) : null,
            attendanceMapper.toPolicyResponse(policy)
        );
    }

    public PageResponse<AttendanceRecordResponse> getMyAttendance(
        LocalDate startDate,
        LocalDate endDate,
        Integer year,
        Integer month,
        AttendanceStatus status,
        int page,
        int size,
        String sortBy,
        String sortDir,
        AuthUserPrincipal principal
    ) {
        Employee employee = requireCurrentEmployee(principal);
        DateRange range = resolveOptionalDateRange(startDate, endDate, year, month);
        return queryAttendancePage(
            null,
            null,
            employee.getId(),
            status,
            range.startDate(),
            range.endDate(),
            page,
            size,
            sortBy,
            sortDir
        );
    }

    public PageResponse<AttendanceRecordResponse> listAttendance(
        String search,
        UUID departmentId,
        UUID employeeId,
        AttendanceStatus status,
        LocalDate startDate,
        LocalDate endDate,
        Integer year,
        Integer month,
        int page,
        int size,
        String sortBy,
        String sortDir
    ) {
        DateRange range = resolveOptionalDateRange(startDate, endDate, year, month);
        return queryAttendancePage(
            search,
            departmentId,
            employeeId,
            status,
            range.startDate(),
            range.endDate(),
            page,
            size,
            sortBy,
            sortDir
        );
    }

    public AttendanceRecordResponse getAttendanceById(UUID id, AuthUserPrincipal principal) {
        AttendanceRecord record = attendanceRecordRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attendance record not found."));

        if (!isPrivilegedReader(principal)) {
            Employee currentEmployee = requireCurrentEmployee(principal);
            if (!record.getEmployee().getId().equals(currentEmployee.getId())) {
                throw new AccessDeniedException("You do not have permission to view another employee's attendance record.");
            }
        }

        return attendanceMapper.toResponse(record);
    }

    public PageResponse<AttendanceRecordResponse> getEmployeeAttendance(
        UUID employeeId,
        LocalDate startDate,
        LocalDate endDate,
        Integer year,
        Integer month,
        AttendanceStatus status,
        int page,
        int size,
        String sortBy,
        String sortDir,
        AuthUserPrincipal principal
    ) {
        if (!isPrivilegedReader(principal)) {
            Employee currentEmployee = requireCurrentEmployee(principal);
            if (!currentEmployee.getId().equals(employeeId)) {
                throw new AccessDeniedException("You do not have permission to view another employee's attendance history.");
            }
        } else if (!employeeRepository.existsById(employeeId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Employee not found.");
        }

        DateRange range = resolveOptionalDateRange(startDate, endDate, year, month);
        return queryAttendancePage(
            null,
            null,
            employeeId,
            status,
            range.startDate(),
            range.endDate(),
            page,
            size,
            sortBy,
            sortDir
        );
    }

    @Transactional
    public AttendanceRecordResponse correctAttendance(
        UUID id,
        CorrectAttendanceRequest request,
        AuthUserPrincipal principal
    ) {
        AttendanceRecord record = attendanceRecordRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Attendance record not found."));

        if (request.checkOutTime() != null && request.checkInTime() == null) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Check-in time is required when check-out time is supplied."
            );
        }
        if (request.checkInTime() != null && request.checkOutTime() != null
            && !request.checkOutTime().isAfter(request.checkInTime())) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Check-out time must be later than check-in time."
            );
        }

        AttendancePolicy policy = resolveOrCreatePolicy();
        ZoneId businessZone = parseZone(policy.getTimezone());

        record.setCheckInTime(request.checkInTime());
        record.setCheckOutTime(request.checkOutTime());
        record.setStatus(request.status());

        if (request.checkInTime() != null && countsAsWorkedStatus(request.status())) {
            record.setLateMinutes(calculateLateMinutes(request.checkInTime(), businessZone, policy));
            if (request.checkOutTime() != null) {
                record.setTotalWorkingMinutes(calculateWorkingMinutes(request.checkInTime(), request.checkOutTime()));
                record.setEarlyDepartureMinutes(calculateEarlyDepartureMinutes(request.checkOutTime(), businessZone, policy));
            } else {
                record.setTotalWorkingMinutes(null);
                record.setEarlyDepartureMinutes(0);
            }
        } else if (request.checkInTime() != null) {
            record.setLateMinutes(0);
            record.setTotalWorkingMinutes(
                request.checkOutTime() != null
                    ? calculateWorkingMinutes(request.checkInTime(), request.checkOutTime())
                    : null
            );
            record.setEarlyDepartureMinutes(0);
        } else {
            record.setTotalWorkingMinutes(null);
            record.setLateMinutes(0);
            record.setEarlyDepartureMinutes(0);
        }

        if (request.remarks() != null) {
            record.setRemarks(normalizeOptionalText(request.remarks()));
        }

        record.setManuallyCorrected(true);
        record.setCorrectionReason(request.reason().trim());
        record.setCorrectedBy(principal.getUser());
        record.setCorrectedAt(OffsetDateTime.now(clock));

        AttendanceRecord saved = attendanceRecordRepository.save(record);
        Employee emp = saved.getEmployee();
        eventPublisher.publishEvent(new AttendanceCorrectedEvent(
            saved.getId(),
            emp.getId(),
            emp.getUser() != null ? emp.getUser().getId() : null,
            emp.getEmployeeCode(),
            (emp.getFirstName() + " " + emp.getLastName()).trim(),
            saved.getAttendanceDate(),
            saved.getStatus().name(),
            principal.getUser().getId(),
            SecurityActorResolver.formatName(principal.getUser()),
            saved.getId() + ":" + saved.getCorrectedAt()
        ));
        return attendanceMapper.toResponse(saved);
    }

    public AttendanceSummaryResponse getSummary(
        LocalDate startDate,
        LocalDate endDate,
        Integer year,
        Integer month,
        UUID departmentId,
        UUID employeeId,
        AuthUserPrincipal principal
    ) {
        UUID effectiveEmployeeId = employeeId;
        UUID effectiveDepartmentId = departmentId;

        if (!isPrivilegedReader(principal)) {
            Employee currentEmployee = requireCurrentEmployee(principal);
            if (departmentId != null) {
                throw new AccessDeniedException("Employees cannot request department-wide attendance summaries.");
            }
            if (employeeId != null && !employeeId.equals(currentEmployee.getId())) {
                throw new AccessDeniedException("Employees can view only their own attendance summary.");
            }
            effectiveEmployeeId = currentEmployee.getId();
            effectiveDepartmentId = null;
        }

        DateRange range = resolveRequiredDateRange(startDate, endDate, year, month);
        List<StatusAggregateProjection> aggregates;
        if (effectiveEmployeeId != null) {
            aggregates = attendanceRecordRepository.aggregateStatusSummaryByEmployee(
                effectiveEmployeeId,
                range.startDate(),
                range.endDate()
            );
        } else if (effectiveDepartmentId != null) {
            aggregates = attendanceRecordRepository.aggregateStatusSummaryByDepartment(
                effectiveDepartmentId,
                range.startDate(),
                range.endDate()
            );
        } else {
            aggregates = attendanceRecordRepository.aggregateStatusSummary(
                range.startDate(),
                range.endDate()
            );
        }

        return buildSummaryResponse(range.startDate(), range.endDate(), aggregates);
    }

    public AttendanceReportResponse getReports(
        LocalDate startDate,
        LocalDate endDate,
        Integer year,
        Integer month,
        UUID departmentId,
        String search,
        int page,
        int size
    ) {
        DateRange range = resolveRequiredDateRange(startDate, endDate, year, month);
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        List<EmployeeReportProjection> projections = attendanceRecordRepository.aggregateEmployeeReport(
            range.startDate(),
            range.endDate()
        );

        String normalizedSearch = search != null ? search.trim().toLowerCase(Locale.ROOT) : "";
        List<AttendanceReportRowResponse> filtered = projections.stream()
            .filter(row -> departmentId == null || departmentId.equals(row.getDepartmentId()))
            .filter(row -> {
                if (normalizedSearch.isEmpty()) {
                    return true;
                }
                String fullName = ((row.getFirstName() != null ? row.getFirstName() : "") + " "
                    + (row.getLastName() != null ? row.getLastName() : "")).toLowerCase(Locale.ROOT);
                String code = row.getEmployeeCode() != null ? row.getEmployeeCode().toLowerCase(Locale.ROOT) : "";
                String dept = row.getDepartmentName() != null ? row.getDepartmentName().toLowerCase(Locale.ROOT) : "";
                return fullName.contains(normalizedSearch) || code.contains(normalizedSearch) || dept.contains(normalizedSearch);
            })
            .sorted(Comparator.comparing(EmployeeReportProjection::getFirstName, Comparator.nullsLast(String::compareToIgnoreCase)))
            .map(this::toReportRow)
            .toList();

        AttendanceSummaryResponse summary = summarizeReportRows(range.startDate(), range.endDate(), filtered);

        int fromIndex = Math.min(boundedPage * boundedSize, filtered.size());
        int toIndex = Math.min(fromIndex + boundedSize, filtered.size());
        List<AttendanceReportRowResponse> pageItems = filtered.subList(fromIndex, toIndex);
        int totalPages = filtered.isEmpty() ? 0 : (int) Math.ceil((double) filtered.size() / boundedSize);

        PageResponse<AttendanceReportRowResponse> pagedEmployees = new PageResponse<>(
            pageItems,
            boundedPage,
            boundedSize,
            filtered.size(),
            totalPages,
            boundedPage == 0,
            totalPages == 0 || boundedPage >= totalPages - 1
        );

        return new AttendanceReportResponse(summary, pagedEmployees);
    }

    public AttendancePolicyResponse getPolicy() {
        return attendanceMapper.toPolicyResponse(resolvePolicyReadOnly());
    }

    @Transactional
    public AttendancePolicyResponse updatePolicy(AttendancePolicyRequest request) {
        parseZone(request.timezone().trim());
        if (!request.workEndTime().isAfter(request.workStartTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Work end time must be later than work start time.");
        }
        if (request.minFullDayMinutes() < request.minHalfDayMinutes()) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Minimum full-day minutes cannot be less than minimum half-day minutes."
            );
        }

        AttendancePolicy policy = resolveOrCreatePolicy();
        policy.setTimezone(request.timezone().trim());
        policy.setWorkStartTime(request.workStartTime());
        policy.setWorkEndTime(request.workEndTime());
        policy.setGracePeriodMinutes(request.gracePeriodMinutes());
        policy.setMinFullDayMinutes(request.minFullDayMinutes());
        policy.setMinHalfDayMinutes(request.minHalfDayMinutes());
        policy.setWeeklyOffDays(new LinkedHashSet<>(request.weeklyOffDays()));

        return attendanceMapper.toPolicyResponse(attendancePolicyRepository.save(policy));
    }

    private PageResponse<AttendanceRecordResponse> queryAttendancePage(
        String search,
        UUID departmentId,
        UUID employeeId,
        AttendanceStatus status,
        LocalDate startDate,
        LocalDate endDate,
        int page,
        int size,
        String sortBy,
        String sortDir
    ) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(boundedPage, boundedSize, resolveSort(sortBy, sortDir));

        Specification<AttendanceRecord> spec = buildSpecification(
            search,
            departmentId,
            employeeId,
            status,
            startDate,
            endDate
        );

        Page<AttendanceRecordResponse> mapped = attendanceRecordRepository.findAll(spec, pageable)
            .map(attendanceMapper::toResponse);

        return PageResponse.from(mapped);
    }

    private Specification<AttendanceRecord> buildSpecification(
        String search,
        UUID departmentId,
        UUID employeeId,
        AttendanceStatus status,
        LocalDate startDate,
        LocalDate endDate
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<AttendanceRecord, Employee> employeeJoin = root.join("employee", JoinType.INNER);

            if (employeeId != null) {
                predicates.add(cb.equal(employeeJoin.get("id"), employeeId));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(employeeJoin.join("department", JoinType.LEFT).get("id"), departmentId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("attendanceDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("attendanceDate"), endDate));
            }
            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(
                    cb.or(
                        cb.like(cb.lower(employeeJoin.get("firstName")), pattern),
                        cb.like(cb.lower(employeeJoin.get("lastName")), pattern),
                        cb.like(cb.lower(employeeJoin.get("employeeCode")), pattern)
                    )
                );
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private Sort resolveSort(String sortBy, String sortDir) {
        String field = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "attendanceDate";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;

        return switch (field) {
            case "employeeName" -> Sort.by(direction, "employee.firstName", "employee.lastName")
                .and(Sort.by(Sort.Direction.DESC, "attendanceDate"));
            case "checkInTime" -> Sort.by(direction, "checkInTime")
                .and(Sort.by(Sort.Direction.DESC, "attendanceDate"));
            case "totalWorkingMinutes" -> Sort.by(direction, "totalWorkingMinutes")
                .and(Sort.by(Sort.Direction.DESC, "attendanceDate"));
            case "status" -> Sort.by(direction, "status")
                .and(Sort.by(Sort.Direction.DESC, "attendanceDate"));
            default -> Sort.by(direction, "attendanceDate")
                .and(Sort.by(Sort.Direction.DESC, "createdAt"));
        };
    }

    private DateRange resolveOptionalDateRange(LocalDate startDate, LocalDate endDate, Integer year, Integer month) {
        if (startDate == null && endDate == null && year == null && month == null) {
            return new DateRange(null, null);
        }
        return resolveRequiredDateRange(startDate, endDate, year, month);
    }

    private DateRange resolveRequiredDateRange(LocalDate startDate, LocalDate endDate, Integer year, Integer month) {
        ZoneId zone = parseZone(resolvePolicyReadOnly().getTimezone());
        LocalDate today = OffsetDateTime.now(clock).atZoneSameInstant(zone).toLocalDate();

        LocalDate resolvedStart = startDate;
        LocalDate resolvedEnd = endDate;

        if (resolvedStart == null && resolvedEnd == null && month != null) {
            if (month < 1 || month > 12) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Month must be between 1 and 12.");
            }
            int targetYear = year != null ? year : today.getYear();
            YearMonth ym = YearMonth.of(targetYear, month);
            resolvedStart = ym.atDay(1);
            resolvedEnd = ym.atEndOfMonth();
        } else {
            if (resolvedStart == null && resolvedEnd == null) {
                YearMonth currentMonth = YearMonth.from(today);
                resolvedStart = currentMonth.atDay(1);
                resolvedEnd = currentMonth.atEndOfMonth();
            } else if (resolvedStart == null) {
                resolvedStart = resolvedEnd.withDayOfMonth(1);
            } else if (resolvedEnd == null) {
                resolvedEnd = resolvedStart.withDayOfMonth(resolvedStart.lengthOfMonth());
            }
        }

        if (resolvedStart.isAfter(resolvedEnd)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
        }

        return new DateRange(resolvedStart, resolvedEnd);
    }

    private AttendanceSummaryResponse buildSummaryResponse(
        LocalDate startDate,
        LocalDate endDate,
        List<StatusAggregateProjection> aggregates
    ) {
        long present = 0;
        long late = 0;
        long halfDay = 0;
        long absent = 0;
        long onLeave = 0;
        long holiday = 0;
        long weeklyOff = 0;
        long totalMinutes = 0;

        for (StatusAggregateProjection projection : aggregates) {
            long count = projection.getCount() != null ? projection.getCount() : 0L;
            long mins = projection.getTotalMinutes() != null ? projection.getTotalMinutes() : 0L;
            totalMinutes += mins;

            switch (projection.getStatus()) {
                case PRESENT -> present += count;
                case LATE -> late += count;
                case HALF_DAY -> halfDay += count;
                case ABSENT -> absent += count;
                case ON_LEAVE -> onLeave += count;
                case HOLIDAY -> holiday += count;
                case WEEKLY_OFF -> weeklyOff += count;
            }
        }

        return computeSummaryMetrics(
            startDate,
            endDate,
            present,
            late,
            halfDay,
            absent,
            onLeave,
            holiday,
            weeklyOff,
            totalMinutes
        );
    }

    private AttendanceSummaryResponse summarizeReportRows(
        LocalDate startDate,
        LocalDate endDate,
        List<AttendanceReportRowResponse> rows
    ) {
        long present = 0;
        long late = 0;
        long halfDay = 0;
        long absent = 0;
        long onLeave = 0;
        long holiday = 0;
        long weeklyOff = 0;
        long totalMinutes = 0;

        for (AttendanceReportRowResponse row : rows) {
            present += row.presentCount();
            late += row.lateCount();
            halfDay += row.halfDayCount();
            absent += row.absentCount();
            onLeave += row.onLeaveCount();
            holiday += row.holidayCount();
            weeklyOff += row.weeklyOffCount();
            totalMinutes += row.totalWorkingMinutes();
        }

        return computeSummaryMetrics(
            startDate,
            endDate,
            present,
            late,
            halfDay,
            absent,
            onLeave,
            holiday,
            weeklyOff,
            totalMinutes
        );
    }

    private AttendanceSummaryResponse computeSummaryMetrics(
        LocalDate startDate,
        LocalDate endDate,
        long present,
        long late,
        long halfDay,
        long absent,
        long onLeave,
        long holiday,
        long weeklyOff,
        long totalMinutes
    ) {
        long totalRecords = present + late + halfDay + absent + onLeave + holiday + weeklyOff;
        long workedRecords = present + late + halfDay;
        double averageWorkingMinutes = workedRecords > 0 ? roundTwoDecimals((double) totalMinutes / workedRecords) : 0.0;
        double attendancePercentage = calculateAttendancePercentage(present, late, halfDay, absent);

        return new AttendanceSummaryResponse(
            startDate,
            endDate,
            totalRecords,
            present,
            late,
            halfDay,
            absent,
            onLeave,
            holiday,
            weeklyOff,
            totalMinutes,
            averageWorkingMinutes,
            attendancePercentage
        );
    }

    private AttendanceReportRowResponse toReportRow(EmployeeReportProjection p) {
        long present = safeLong(p.getPresentCount());
        long late = safeLong(p.getLateCount());
        long halfDay = safeLong(p.getHalfDayCount());
        long absent = safeLong(p.getAbsentCount());
        long onLeave = safeLong(p.getOnLeaveCount());
        long holiday = safeLong(p.getHolidayCount());
        long weeklyOff = safeLong(p.getWeeklyOffCount());
        long totalRecords = safeLong(p.getTotalRecords());
        long totalMinutes = safeLong(p.getTotalWorkingMinutes());

        long workedRecords = present + late + halfDay;
        double avgMinutes = workedRecords > 0 ? roundTwoDecimals((double) totalMinutes / workedRecords) : 0.0;
        double percentage = calculateAttendancePercentage(present, late, halfDay, absent);
        String fullName = ((p.getFirstName() != null ? p.getFirstName() : "") + " "
            + (p.getLastName() != null ? p.getLastName() : "")).trim();

        return new AttendanceReportRowResponse(
            p.getEmployeeId(),
            p.getEmployeeCode(),
            fullName,
            p.getDepartmentId(),
            p.getDepartmentName(),
            totalRecords,
            present,
            late,
            halfDay,
            absent,
            onLeave,
            holiday,
            weeklyOff,
            totalMinutes,
            avgMinutes,
            percentage
        );
    }

    /**
     * Approved leave, holiday, and weekly-off records are excluded from the denominator so
     * sanctioned non-working days do not penalize attendance percentage.
     */
    private double calculateAttendancePercentage(long present, long late, long halfDay, long absent) {
        long countableDays = present + late + halfDay + absent;
        if (countableDays <= 0) {
            return 0.0;
        }
        double effectivePresent = present + late + (0.5 * halfDay);
        return roundTwoDecimals((effectivePresent * 100.0) / countableDays);
    }

    private double roundTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private long safeLong(Long value) {
        return value != null ? value : 0L;
    }

    private int calculateLateMinutes(OffsetDateTime checkInTime, ZoneId businessZone, AttendancePolicy policy) {
        LocalTime localCheckIn = checkInTime.atZoneSameInstant(businessZone).toLocalTime();
        LocalTime cutoff = policy.getWorkStartTime().plusMinutes(policy.getGracePeriodMinutes());
        if (localCheckIn.isAfter(cutoff)) {
            return (int) Math.max(0, Duration.between(policy.getWorkStartTime(), localCheckIn).toMinutes());
        }
        return 0;
    }

    private int calculateEarlyDepartureMinutes(OffsetDateTime checkOutTime, ZoneId businessZone, AttendancePolicy policy) {
        LocalTime localCheckOut = checkOutTime.atZoneSameInstant(businessZone).toLocalTime();
        if (localCheckOut.isBefore(policy.getWorkEndTime())) {
            return (int) Math.max(0, Duration.between(localCheckOut, policy.getWorkEndTime()).toMinutes());
        }
        return 0;
    }

    private int calculateWorkingMinutes(OffsetDateTime checkInTime, OffsetDateTime checkOutTime) {
        return (int) Math.max(0, Duration.between(checkInTime, checkOutTime).toMinutes());
    }

    private AttendanceStatus deriveStatusFromAttendance(
        int workingMinutes,
        int lateMinutes,
        AttendancePolicy policy
    ) {
        if (workingMinutes < policy.getMinHalfDayMinutes()) {
            return AttendanceStatus.ABSENT;
        }
        if (workingMinutes < policy.getMinFullDayMinutes()) {
            return AttendanceStatus.HALF_DAY;
        }
        return lateMinutes > 0 ? AttendanceStatus.LATE : AttendanceStatus.PRESENT;
    }

    private boolean countsAsWorkedStatus(AttendanceStatus status) {
        return status == AttendanceStatus.PRESENT
            || status == AttendanceStatus.LATE
            || status == AttendanceStatus.HALF_DAY;
    }

    private AttendancePolicy resolvePolicyReadOnly() {
        return attendancePolicyRepository.findByPolicyKey(DEFAULT_POLICY_KEY)
            .orElseGet(this::buildDefaultPolicyFromProperties);
    }

    private AttendancePolicy resolveOrCreatePolicy() {
        return attendancePolicyRepository.findByPolicyKey(DEFAULT_POLICY_KEY)
            .orElseGet(() -> attendancePolicyRepository.save(buildDefaultPolicyFromProperties()));
    }

    private AttendancePolicy buildDefaultPolicyFromProperties() {
        AttendancePolicy policy = new AttendancePolicy();
        policy.setPolicyKey(DEFAULT_POLICY_KEY);
        policy.setTimezone(attendanceProperties.getTimezone());
        policy.setWorkStartTime(attendanceProperties.getWorkStartTime());
        policy.setWorkEndTime(attendanceProperties.getWorkEndTime());
        policy.setGracePeriodMinutes(attendanceProperties.getGracePeriodMinutes());
        policy.setMinFullDayMinutes(attendanceProperties.getMinFullDayMinutes());
        policy.setMinHalfDayMinutes(attendanceProperties.getMinHalfDayMinutes());
        policy.setWeeklyOffDays(new LinkedHashSet<>(attendanceProperties.getWeeklyOffDays()));
        return policy;
    }

    private ZoneId parseZone(String timezone) {
        try {
            return ZoneId.of(timezone);
        } catch (DateTimeException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid timezone identifier: " + timezone);
        }
    }

    private Employee requireCurrentEmployee(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication is required.");
        }
        return employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "No employee record is linked to your user account."
            ));
    }

    private void validateEmployeeEligibility(Employee employee) {
        if (employee.getEmploymentStatus() == EmploymentStatus.ON_LEAVE) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot record attendance while employee status is ON_LEAVE."
            );
        }
        if (!isEligibleForSelfAttendance(employee)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Only active employees can record attendance."
            );
        }
    }

    private boolean isEligibleForSelfAttendance(Employee employee) {
        return employee.getEmploymentStatus() == EmploymentStatus.ACTIVE
            && employee.getUser() != null
            && employee.getUser().getStatus() == AccountStatus.ACTIVE;
    }

    private boolean isPrivilegedReader(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            return false;
        }
        Role role = principal.getUser().getRole();
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN || role == Role.SENIOR_MANAGER;
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private record DateRange(LocalDate startDate, LocalDate endDate) {}
}
