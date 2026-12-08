package com.hrmspro.modules.leave.service;

import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.config.LeaveProperties;
import com.hrmspro.modules.leave.domain.HalfDaySession;
import com.hrmspro.modules.leave.domain.LeaveBalance;
import com.hrmspro.modules.leave.domain.LeaveBalanceAdjustment;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.dto.AdjustLeaveBalanceRequest;
import com.hrmspro.modules.leave.dto.CancelLeaveRequest;
import com.hrmspro.modules.leave.dto.CreateLeaveRequest;
import com.hrmspro.modules.leave.dto.LeaveBalanceResponse;
import com.hrmspro.modules.leave.dto.LeaveRequestResponse;
import com.hrmspro.modules.leave.dto.LeaveTypeRequest;
import com.hrmspro.modules.leave.dto.LeaveTypeResponse;
import com.hrmspro.modules.leave.dto.ReviewLeaveRequest;
import com.hrmspro.modules.leave.mapper.LeaveMapper;
import com.hrmspro.modules.leave.repository.LeaveBalanceAdjustmentRepository;
import com.hrmspro.modules.leave.repository.LeaveBalanceRepository;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.leave.repository.LeaveTypeRepository;
import com.hrmspro.modules.settings.domain.Holiday;
import com.hrmspro.modules.settings.domain.OrganizationSetting;
import com.hrmspro.modules.settings.repository.HolidayRepository;
import com.hrmspro.modules.settings.repository.OrganizationSettingRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.shared.events.LeaveLifecycleEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import com.hrmspro.shared.security.SecurityActorResolver;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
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
public class LeaveService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final BigDecimal HALF_DAY_VALUE = new BigDecimal("0.5");
    private static final Set<LeaveStatus> OVERLAPPING_STATUSES = EnumSet.of(
        LeaveStatus.PENDING,
        LeaveStatus.APPROVED
    );

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveBalanceAdjustmentRepository leaveBalanceAdjustmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final AttendancePolicyRepository attendancePolicyRepository;
    private final LeaveProperties leaveProperties;
    private final LeaveMapper leaveMapper;
    private final LeaveEventNotifier leaveEventNotifier;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private HolidayRepository holidayRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private OrganizationSettingRepository orgSettingRepository;

    public LeaveService(
        LeaveTypeRepository leaveTypeRepository,
        LeaveRequestRepository leaveRequestRepository,
        LeaveBalanceRepository leaveBalanceRepository,
        LeaveBalanceAdjustmentRepository leaveBalanceAdjustmentRepository,
        EmployeeRepository employeeRepository,
        AttendanceRecordRepository attendanceRecordRepository,
        AttendancePolicyRepository attendancePolicyRepository,
        LeaveProperties leaveProperties,
        LeaveMapper leaveMapper,
        LeaveEventNotifier leaveEventNotifier,
        ApplicationEventPublisher eventPublisher,
        Clock clock
    ) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveBalanceAdjustmentRepository = leaveBalanceAdjustmentRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.attendancePolicyRepository = attendancePolicyRepository;
        this.leaveProperties = leaveProperties;
        this.leaveMapper = leaveMapper;
        this.leaveEventNotifier = leaveEventNotifier;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public LeaveRequestResponse applyLeave(CreateLeaveRequest request, AuthUserPrincipal principal) {
        Employee employee = requireCurrentEmployee(principal);
        if (employee.getUser() == null || employee.getUser().getStatus() != AccountStatus.ACTIVE
            || employee.getEmploymentStatus() == EmploymentStatus.INACTIVE
            || employee.getEmploymentStatus() == EmploymentStatus.TERMINATED) {
            throw new ApiException(HttpStatus.CONFLICT, "Only active employees can apply for leave.");
        }

        LeaveType leaveType = leaveTypeRepository.findById(request.leaveTypeId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave type not found."));
        if (!leaveType.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected leave type is not active.");
        }

        LocalDate startDate = request.startDate();
        LocalDate endDate = request.endDate();
        if (startDate.isAfter(endDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
        }

        LocalDate businessToday = currentBusinessDate();
        LocalDate earliestAllowed = businessToday.minusDays(Math.max(0, leaveProperties.getMaxPastDaysAllowed()));
        if (startDate.isBefore(earliestAllowed)) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Leave start date cannot be earlier than " + earliestAllowed + "."
            );
        }

        LocalDate latestAllowed = businessToday.plusDays(Math.max(1, leaveProperties.getMaxAdvanceDaysAllowed()));
        if (endDate.isAfter(latestAllowed)) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Leave end date cannot be beyond " + latestAllowed + "."
            );
        }

        if (startDate.getYear() != endDate.getYear()) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Leave requests spanning multiple calendar years must be submitted separately per year."
            );
        }

        BigDecimal totalDays = calculateLeaveDays(startDate, endDate, request.halfDay(), request.halfDaySession(), leaveType);

        if (leaveType.getMaximumConsecutiveDays() != null
            && totalDays.compareTo(BigDecimal.valueOf(leaveType.getMaximumConsecutiveDays())) > 0) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Requested duration exceeds the maximum limit of " + leaveType.getMaximumConsecutiveDays()
                    + " consecutive days for " + leaveType.getName() + "."
            );
        }

        if (leaveRequestRepository.existsOverlappingRequest(employee.getId(), OVERLAPPING_STATUSES, startDate, endDate)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "You already have an active pending or approved leave request overlapping these dates."
            );
        }

        int targetYear = startDate.getYear();
        LeaveBalance balance = lockOrProvisionBalance(employee, leaveType, targetYear);
        BigDecimal available = balance.getRemainingDays().subtract(balance.getPendingDays());
        if (available.compareTo(totalDays) < 0) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Insufficient " + leaveType.getName() + " balance. Available: "
                    + available.max(BigDecimal.ZERO) + " days, requested: " + totalDays + " days."
            );
        }

        balance.setPendingDays(balance.getPendingDays().add(totalDays).setScale(1, RoundingMode.HALF_UP));
        leaveBalanceRepository.save(balance);

        LeaveRequest leaveRequest = new LeaveRequest();
        leaveRequest.setEmployee(employee);
        leaveRequest.setLeaveType(leaveType);
        leaveRequest.setStartDate(startDate);
        leaveRequest.setEndDate(endDate);
        leaveRequest.setTotalDays(totalDays);
        leaveRequest.setHalfDay(request.halfDay());
        leaveRequest.setHalfDaySession(request.halfDay() ? request.halfDaySession() : null);
        leaveRequest.setReason(request.reason().trim());
        leaveRequest.setStatus(LeaveStatus.PENDING);

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        leaveEventNotifier.notifySubmitted(saved);
        publishLeaveEvent(saved, LeaveLifecycleEvent.Action.REQUESTED, principal.getUser());
        return leaveMapper.toLeaveRequestResponse(saved);
    }

    public PageResponse<LeaveRequestResponse> getMyRequests(
        LeaveStatus status,
        UUID leaveTypeId,
        LocalDate startDate,
        LocalDate endDate,
        String search,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        Employee employee = requireCurrentEmployee(principal);
        validateDateRangeIfPresent(startDate, endDate);
        return queryLeaveRequests(
            search,
            employee.getId(),
            null,
            leaveTypeId,
            status,
            startDate,
            endDate,
            null,
            page,
            size
        );
    }

    public LeaveRequestResponse getMyRequest(UUID id, AuthUserPrincipal principal) {
        Employee employee = requireCurrentEmployee(principal);
        LeaveRequest leaveRequest = leaveRequestRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave request not found."));
        if (!leaveRequest.getEmployee().getId().equals(employee.getId())) {
            throw new AccessDeniedException("You do not have permission to view another employee's leave request.");
        }
        return leaveMapper.toLeaveRequestResponse(leaveRequest);
    }

    @Transactional
    public List<LeaveBalanceResponse> getMyBalances(Integer year, AuthUserPrincipal principal) {
        Employee employee = requireCurrentEmployee(principal);
        int targetYear = year != null ? year : currentBusinessDate().getYear();
        ensureBalancesProvisionedForEmployee(employee, targetYear);
        return leaveBalanceRepository.findByEmployee_IdAndYearOrderByLeaveType_NameAsc(employee.getId(), targetYear)
            .stream()
            .map(leaveMapper::toLeaveBalanceResponse)
            .toList();
    }

    @Transactional
    public LeaveRequestResponse cancelLeave(UUID id, CancelLeaveRequest request, AuthUserPrincipal principal) {
        LeaveRequest leaveRequest = leaveRequestRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave request not found."));

        boolean isAdmin = isAdmin(principal);
        if (!isAdmin) {
            Employee currentEmployee = requireCurrentEmployee(principal);
            if (!leaveRequest.getEmployee().getId().equals(currentEmployee.getId())) {
                throw new AccessDeniedException("You do not have permission to cancel another employee's leave request.");
            }
        }

        if (leaveRequest.getStatus() == LeaveStatus.REJECTED || leaveRequest.getStatus() == LeaveStatus.CANCELLED) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Leave request with status " + leaveRequest.getStatus() + " cannot be cancelled."
            );
        }

        LocalDate today = currentBusinessDate();
        if (leaveRequest.getStatus() == LeaveStatus.APPROVED
            && leaveProperties.isAllowCancelApprovedFutureOnly()
            && leaveRequest.getStartDate().isBefore(today)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Approved leave that has already started cannot be cancelled directly."
            );
        }

        LeaveBalance balance = lockOrProvisionBalance(
            leaveRequest.getEmployee(),
            leaveRequest.getLeaveType(),
            leaveRequest.getStartDate().getYear()
        );

        if (leaveRequest.getStatus() == LeaveStatus.PENDING) {
            balance.setPendingDays(
                balance.getPendingDays().subtract(leaveRequest.getTotalDays()).max(BigDecimal.ZERO)
            );
        } else if (leaveRequest.getStatus() == LeaveStatus.APPROVED) {
            balance.setUsedDays(
                balance.getUsedDays().subtract(leaveRequest.getTotalDays()).max(BigDecimal.ZERO)
            );
            removeAutoLeaveAttendance(
                leaveRequest.getEmployee().getId(),
                leaveRequest.getStartDate(),
                leaveRequest.getEndDate()
            );
        }
        leaveBalanceRepository.save(balance);

        leaveRequest.setStatus(LeaveStatus.CANCELLED);
        leaveRequest.setCancelledAt(OffsetDateTime.now(clock));
        leaveRequest.setCancellationReason(normalizeOptionalText(request != null ? request.reason() : null));

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        leaveEventNotifier.notifyCancelled(saved);
        publishLeaveEvent(saved, LeaveLifecycleEvent.Action.CANCELLED, principal.getUser());
        return leaveMapper.toLeaveRequestResponse(saved);
    }

    public PageResponse<LeaveRequestResponse> getPendingRequests(
        String search,
        UUID departmentId,
        UUID leaveTypeId,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        UUID managerScopeUserId = resolveReviewerScopeUserId(principal);
        return queryLeaveRequests(
            search,
            null,
            departmentId,
            leaveTypeId,
            LeaveStatus.PENDING,
            null,
            null,
            managerScopeUserId,
            page,
            size
        );
    }

    public PageResponse<LeaveRequestResponse> listRequests(
        String search,
        UUID employeeId,
        UUID departmentId,
        UUID leaveTypeId,
        LeaveStatus status,
        LocalDate startDate,
        LocalDate endDate,
        int page,
        int size,
        AuthUserPrincipal principal
    ) {
        validateDateRangeIfPresent(startDate, endDate);
        UUID managerScopeUserId = resolveReviewerScopeUserId(principal);
        return queryLeaveRequests(
            search,
            employeeId,
            departmentId,
            leaveTypeId,
            status,
            startDate,
            endDate,
            managerScopeUserId,
            page,
            size
        );
    }

    public LeaveRequestResponse getRequestById(UUID id, AuthUserPrincipal principal) {
        LeaveRequest leaveRequest = leaveRequestRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave request not found."));

        if (!isAdmin(principal)) {
            User currentUser = principal.getUser();
            boolean isOwner = leaveRequest.getEmployee().getUser().getId().equals(currentUser.getId());
            if (!isOwner) {
                if (currentUser.getRole() != Role.SENIOR_MANAGER
                    || !isWithinManagerScope(leaveRequest.getEmployee(), currentUser.getId())) {
                    throw new AccessDeniedException("You do not have permission to access this leave request.");
                }
            }
        }

        return leaveMapper.toLeaveRequestResponse(leaveRequest);
    }

    @Transactional
    public LeaveRequestResponse approveLeave(
        UUID id,
        ReviewLeaveRequest request,
        AuthUserPrincipal principal
    ) {
        LeaveRequest leaveRequest = requireReviewablePendingRequest(id, principal);

        LeaveBalance balance = lockOrProvisionBalance(
            leaveRequest.getEmployee(),
            leaveRequest.getLeaveType(),
            leaveRequest.getStartDate().getYear()
        );

        if (balance.getRemainingDays().compareTo(leaveRequest.getTotalDays()) < 0) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot approve: employee has insufficient remaining balance ("
                    + balance.getRemainingDays() + " days remaining)."
            );
        }

        balance.setPendingDays(
            balance.getPendingDays().subtract(leaveRequest.getTotalDays()).max(BigDecimal.ZERO)
        );
        balance.setUsedDays(balance.getUsedDays().add(leaveRequest.getTotalDays()).setScale(1, RoundingMode.HALF_UP));
        leaveBalanceRepository.save(balance);

        syncApprovedLeaveAttendance(leaveRequest);

        leaveRequest.setStatus(LeaveStatus.APPROVED);
        leaveRequest.setReviewedBy(principal.getUser());
        leaveRequest.setReviewedAt(OffsetDateTime.now(clock));
        leaveRequest.setReviewerComments(normalizeOptionalText(request != null ? request.comments() : null));

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        leaveEventNotifier.notifyApproved(saved);
        publishLeaveEvent(saved, LeaveLifecycleEvent.Action.APPROVED, principal.getUser());
        return leaveMapper.toLeaveRequestResponse(saved);
    }

    @Transactional
    public LeaveRequestResponse rejectLeave(
        UUID id,
        ReviewLeaveRequest request,
        AuthUserPrincipal principal
    ) {
        String comments = normalizeOptionalText(request != null ? request.comments() : null);
        if (comments == null || comments.length() < 3) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "A rejection reason of at least 3 characters is required."
            );
        }

        LeaveRequest leaveRequest = requireReviewablePendingRequest(id, principal);

        LeaveBalance balance = lockOrProvisionBalance(
            leaveRequest.getEmployee(),
            leaveRequest.getLeaveType(),
            leaveRequest.getStartDate().getYear()
        );

        balance.setPendingDays(
            balance.getPendingDays().subtract(leaveRequest.getTotalDays()).max(BigDecimal.ZERO)
        );
        leaveBalanceRepository.save(balance);

        leaveRequest.setStatus(LeaveStatus.REJECTED);
        leaveRequest.setReviewedBy(principal.getUser());
        leaveRequest.setReviewedAt(OffsetDateTime.now(clock));
        leaveRequest.setReviewerComments(comments);

        LeaveRequest saved = leaveRequestRepository.save(leaveRequest);
        leaveEventNotifier.notifyRejected(saved);
        publishLeaveEvent(saved, LeaveLifecycleEvent.Action.REJECTED, principal.getUser());
        return leaveMapper.toLeaveRequestResponse(saved);
    }

    private void publishLeaveEvent(LeaveRequest leaveRequest, LeaveLifecycleEvent.Action action, User actor) {
        Employee emp = leaveRequest.getEmployee();
        UUID mgrUserId = emp.getReportingManager() != null && emp.getReportingManager().getUser() != null
            ? emp.getReportingManager().getUser().getId()
            : null;
        UUID headUserId = emp.getDepartment() != null && emp.getDepartment().getDepartmentHead() != null
            ? emp.getDepartment().getDepartmentHead().getId()
            : null;
        eventPublisher.publishEvent(new LeaveLifecycleEvent(
            leaveRequest.getId(),
            emp.getId(),
            emp.getUser() != null ? emp.getUser().getId() : null,
            emp.getEmployeeCode(),
            (emp.getFirstName() + " " + emp.getLastName()).trim(),
            mgrUserId,
            headUserId,
            leaveRequest.getLeaveType().getName(),
            leaveRequest.getStartDate(),
            leaveRequest.getEndDate(),
            action,
            actor != null ? actor.getId() : null,
            SecurityActorResolver.formatName(actor),
            leaveRequest.getId() + ":" + action.name()
        ));
    }

    public List<LeaveTypeResponse> listLeaveTypes(boolean includeInactive, AuthUserPrincipal principal) {
        boolean showAll = includeInactive && isAdmin(principal);
        List<LeaveType> types = showAll
            ? leaveTypeRepository.findAllByOrderByNameAsc()
            : leaveTypeRepository.findByActiveTrueOrderByNameAsc();
        return types.stream().map(leaveMapper::toLeaveTypeResponse).toList();
    }

    @Transactional
    public LeaveTypeResponse createLeaveType(LeaveTypeRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        String name = request.name().trim();

        if (leaveTypeRepository.existsByCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Leave type code '" + code + "' already exists.");
        }
        if (leaveTypeRepository.existsByNameIgnoreCase(name)) {
            throw new ApiException(HttpStatus.CONFLICT, "Leave type name '" + name + "' already exists.");
        }

        LeaveType type = new LeaveType();
        applyLeaveType(type, name, code, request);
        return leaveMapper.toLeaveTypeResponse(leaveTypeRepository.save(type));
    }

    @Transactional
    public LeaveTypeResponse updateLeaveType(UUID id, LeaveTypeRequest request) {
        LeaveType type = leaveTypeRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave type not found."));

        String code = request.code().trim().toUpperCase(Locale.ROOT);
        String name = request.name().trim();

        if (leaveTypeRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Leave type code '" + code + "' already exists.");
        }
        if (leaveTypeRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Leave type name '" + name + "' already exists.");
        }

        applyLeaveType(type, name, code, request);
        return leaveMapper.toLeaveTypeResponse(leaveTypeRepository.save(type));
    }

    public PageResponse<LeaveBalanceResponse> listLeaveBalances(
        String search,
        UUID employeeId,
        UUID departmentId,
        UUID leaveTypeId,
        Integer year,
        int page,
        int size
    ) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Integer effectiveYear = year != null ? year : currentBusinessDate().getYear();

        Pageable pageable = PageRequest.of(
            boundedPage,
            boundedSize,
            Sort.by(Sort.Direction.ASC, "employee.firstName", "leaveType.name")
        );

        Specification<LeaveBalance> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<LeaveBalance, Employee> empJoin = root.join("employee", JoinType.INNER);
            Join<LeaveBalance, LeaveType> typeJoin = root.join("leaveType", JoinType.INNER);

            predicates.add(cb.equal(root.get("year"), effectiveYear));

            if (employeeId != null) {
                predicates.add(cb.equal(empJoin.get("id"), employeeId));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(empJoin.join("department", JoinType.LEFT).get("id"), departmentId));
            }
            if (leaveTypeId != null) {
                predicates.add(cb.equal(typeJoin.get("id"), leaveTypeId));
            }
            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(
                    cb.or(
                        cb.like(cb.lower(empJoin.get("firstName")), pattern),
                        cb.like(cb.lower(empJoin.get("lastName")), pattern),
                        cb.like(cb.lower(empJoin.get("employeeCode")), pattern)
                    )
                );
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return PageResponse.from(leaveBalanceRepository.findAll(spec, pageable).map(leaveMapper::toLeaveBalanceResponse));
    }

    @Transactional
    public LeaveBalanceResponse adjustLeaveBalance(
        UUID id,
        AdjustLeaveBalanceRequest request,
        AuthUserPrincipal principal
    ) {
        LeaveBalance balance = leaveBalanceRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave balance record not found."));

        BigDecimal newAllocated = request.allocatedDays().setScale(1, RoundingMode.HALF_UP);
        BigDecimal newUsed = request.usedDays().setScale(1, RoundingMode.HALF_UP);

        if (newUsed.compareTo(newAllocated) > 0) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Used days cannot exceed allocated days."
            );
        }

        BigDecimal prevAllocated = balance.getAllocatedDays();
        BigDecimal prevUsed = balance.getUsedDays();
        OffsetDateTime now = OffsetDateTime.now(clock);
        String reason = request.reason().trim();

        balance.setAllocatedDays(newAllocated);
        balance.setUsedDays(newUsed);
        balance.setLastAdjustmentReason(reason);
        balance.setLastAdjustedBy(principal.getUser());
        balance.setLastAdjustedAt(now);
        LeaveBalance saved = leaveBalanceRepository.save(balance);

        LeaveBalanceAdjustment adjustment = new LeaveBalanceAdjustment();
        adjustment.setLeaveBalance(saved);
        adjustment.setPreviousAllocatedDays(prevAllocated);
        adjustment.setNewAllocatedDays(newAllocated);
        adjustment.setPreviousUsedDays(prevUsed);
        adjustment.setNewUsedDays(newUsed);
        adjustment.setReason(reason);
        adjustment.setAdjustedBy(principal.getUser());
        adjustment.setAdjustedAt(now);
        leaveBalanceAdjustmentRepository.save(adjustment);

        return leaveMapper.toLeaveBalanceResponse(saved);
    }

    private LeaveRequest requireReviewablePendingRequest(UUID id, AuthUserPrincipal principal) {
        LeaveRequest leaveRequest = leaveRequestRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Leave request not found."));

        User reviewer = principal.getUser();
        if (leaveRequest.getEmployee().getUser().getId().equals(reviewer.getId())) {
            throw new AccessDeniedException("Employees cannot approve or reject their own leave requests.");
        }

        if (!isAdmin(principal)) {
            if (reviewer.getRole() != Role.SENIOR_MANAGER
                || !isWithinManagerScope(leaveRequest.getEmployee(), reviewer.getId())) {
                throw new AccessDeniedException("You are not authorized to review requests outside your reporting scope.");
            }
        }

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Only PENDING leave requests can be reviewed. Current status: " + leaveRequest.getStatus() + "."
            );
        }

        return leaveRequest;
    }

    private PageResponse<LeaveRequestResponse> queryLeaveRequests(
        String search,
        UUID employeeId,
        UUID departmentId,
        UUID leaveTypeId,
        LeaveStatus status,
        LocalDate startDate,
        LocalDate endDate,
        UUID managerScopeUserId,
        int page,
        int size
    ) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(
            boundedPage,
            boundedSize,
            Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Specification<LeaveRequest> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<LeaveRequest, Employee> empJoin = root.join("employee", JoinType.INNER);
            Join<Employee, Department> deptJoin = empJoin.join("department", JoinType.LEFT);

            if (employeeId != null) {
                predicates.add(cb.equal(empJoin.get("id"), employeeId));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(deptJoin.get("id"), departmentId));
            }
            if (leaveTypeId != null) {
                predicates.add(cb.equal(root.join("leaveType", JoinType.INNER).get("id"), leaveTypeId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (startDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("endDate"), startDate));
            }
            if (endDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startDate"), endDate));
            }
            if (managerScopeUserId != null) {
                Join<Employee, Employee> mgrJoin = empJoin.join("reportingManager", JoinType.LEFT);
                Predicate directReport = cb.equal(mgrJoin.join("user", JoinType.LEFT).get("id"), managerScopeUserId);
                Predicate deptHeadReport = cb.equal(deptJoin.join("departmentHead", JoinType.LEFT).get("id"), managerScopeUserId);
                Predicate notSelf = cb.notEqual(empJoin.join("user", JoinType.INNER).get("id"), managerScopeUserId);
                predicates.add(cb.and(notSelf, cb.or(directReport, deptHeadReport)));
            }
            if (search != null && !search.trim().isEmpty()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(
                    cb.or(
                        cb.like(cb.lower(empJoin.get("firstName")), pattern),
                        cb.like(cb.lower(empJoin.get("lastName")), pattern),
                        cb.like(cb.lower(empJoin.get("employeeCode")), pattern)
                    )
                );
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return PageResponse.from(leaveRequestRepository.findAll(spec, pageable).map(leaveMapper::toLeaveRequestResponse));
    }

    private void syncApprovedLeaveAttendance(LeaveRequest leaveRequest) {
        LocalDate date = leaveRequest.getStartDate();
        while (!date.isAfter(leaveRequest.getEndDate())) {
            AttendanceRecord existing = attendanceRecordRepository
                .findByEmployee_IdAndAttendanceDate(leaveRequest.getEmployee().getId(), date)
                .orElse(null);

            if (existing == null) {
                AttendanceRecord created = new AttendanceRecord();
                created.setEmployee(leaveRequest.getEmployee());
                created.setAttendanceDate(date);
                created.setStatus(AttendanceStatus.ON_LEAVE);
                created.setLateMinutes(0);
                created.setEarlyDepartureMinutes(0);
                created.setRemarks("Approved leave (" + leaveRequest.getLeaveType().getCode() + ")");
                attendanceRecordRepository.save(created);
            } else if (!existing.isManuallyCorrected()
                && existing.getCheckInTime() == null
                && existing.getStatus() == AttendanceStatus.ABSENT) {
                existing.setStatus(AttendanceStatus.ON_LEAVE);
                existing.setRemarks("Approved leave (" + leaveRequest.getLeaveType().getCode() + ")");
                attendanceRecordRepository.save(existing);
            }
            date = date.plusDays(1);
        }
    }

    private void removeAutoLeaveAttendance(UUID employeeId, LocalDate startDate, LocalDate endDate) {
        LocalDate date = startDate;
        while (!date.isAfter(endDate)) {
            AttendanceRecord existing = attendanceRecordRepository
                .findByEmployee_IdAndAttendanceDate(employeeId, date)
                .orElse(null);
            if (existing != null
                && existing.getStatus() == AttendanceStatus.ON_LEAVE
                && !existing.isManuallyCorrected()
                && existing.getCheckInTime() == null) {
                attendanceRecordRepository.delete(existing);
            }
            date = date.plusDays(1);
        }
    }

    private BigDecimal calculateLeaveDays(
        LocalDate startDate,
        LocalDate endDate,
        boolean halfDay,
        HalfDaySession halfDaySession,
        LeaveType leaveType
    ) {
        if (halfDay) {
            if (!startDate.equals(endDate)) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Half-day leave can only be requested for a single date."
                );
            }
            if (!leaveType.isHalfDayAllowed()) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Half-day leave is not enabled for " + leaveType.getName() + "."
                );
            }
            if (halfDaySession == null) {
                throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Half-day session (FIRST_HALF or SECOND_HALF) is required."
                );
            }
            return HALF_DAY_VALUE;
        }

        Set<DayOfWeek> configuredWeeklyOffs = Set.of();
        if (leaveProperties.isExcludeConfiguredWeeklyOffs()) {
            configuredWeeklyOffs = attendancePolicyRepository.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)
                .map(AttendancePolicy::getWeeklyOffDays)
                .orElse(Set.of());
        }

        Set<LocalDate> holidayDates = Set.of();
        boolean excludeHolidays = orgSettingRepository == null
            || orgSettingRepository.findBySettingKey(OrganizationSetting.DEFAULT_KEY)
                .map(OrganizationSetting::isExcludeHolidaysFromLeave)
                .orElse(true);
        if (excludeHolidays && holidayRepository != null) {
            holidayDates = holidayRepository
                .findByHolidayDateBetweenAndArchivedFalseAndActiveTrueOrderByHolidayDateAsc(startDate, endDate)
                .stream()
                .filter(h -> !h.isOptionalHoliday())
                .map(Holiday::getHolidayDate)
                .collect(java.util.stream.Collectors.toSet());
        }

        int days = 0;
        LocalDate cursor = startDate;
        while (!cursor.isAfter(endDate)) {
            if (!configuredWeeklyOffs.contains(cursor.getDayOfWeek()) && !holidayDates.contains(cursor)) {
                days++;
            }
            cursor = cursor.plusDays(1);
        }

        if (days <= 0) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Selected date range contains zero chargeable leave days."
            );
        }

        return BigDecimal.valueOf(days).setScale(1, RoundingMode.HALF_UP);
    }

    private void ensureBalancesProvisionedForEmployee(Employee employee, int year) {
        List<LeaveType> activeTypes = leaveTypeRepository.findByActiveTrueOrderByNameAsc();
        for (LeaveType type : activeTypes) {
            if (leaveBalanceRepository.findByEmployee_IdAndLeaveType_IdAndYear(employee.getId(), type.getId(), year)
                .isEmpty()) {
                LeaveBalance balance = createInitialBalance(employee, type, year);
                leaveBalanceRepository.save(balance);
            }
        }
    }

    private LeaveBalance lockOrProvisionBalance(Employee employee, LeaveType type, int year) {
        return leaveBalanceRepository.findWithLockByEmployee_IdAndLeaveType_IdAndYear(employee.getId(), type.getId(), year)
            .orElseGet(() -> leaveBalanceRepository.save(createInitialBalance(employee, type, year)));
    }

    private LeaveBalance createInitialBalance(Employee employee, LeaveType type, int year) {
        LeaveBalance balance = new LeaveBalance();
        balance.setEmployee(employee);
        balance.setLeaveType(type);
        balance.setYear(year);
        balance.setAllocatedDays(type.getDefaultAnnualAllowance().setScale(1, RoundingMode.HALF_UP));
        balance.setUsedDays(BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));
        balance.setPendingDays(BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));
        balance.recalculateRemaining();
        return balance;
    }

    private void applyLeaveType(LeaveType type, String name, String code, LeaveTypeRequest request) {
        type.setName(name);
        type.setCode(code);
        type.setDescription(normalizeOptionalText(request.description()));
        type.setDefaultAnnualAllowance(request.defaultAnnualAllowance().setScale(1, RoundingMode.HALF_UP));
        type.setMaximumConsecutiveDays(request.maximumConsecutiveDays());
        type.setPaid(request.paid());
        type.setHalfDayAllowed(request.halfDayAllowed());
        type.setActive(request.active());
    }

    private LocalDate currentBusinessDate() {
        String tz = attendancePolicyRepository.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)
            .map(AttendancePolicy::getTimezone)
            .orElse("Asia/Kolkata");
        return OffsetDateTime.now(clock).atZoneSameInstant(ZoneId.of(tz)).toLocalDate();
    }

    private void validateDateRangeIfPresent(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Start date must not be after end date.");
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

    private UUID resolveReviewerScopeUserId(AuthUserPrincipal principal) {
        if (isAdmin(principal)) {
            return null;
        }
        if (principal.getUser().getRole() == Role.SENIOR_MANAGER) {
            return principal.getUser().getId();
        }
        throw new AccessDeniedException("You do not have permission to view team leave requests.");
    }

    private boolean isWithinManagerScope(Employee targetEmployee, UUID managerUserId) {
        boolean isDirectReport = targetEmployee.getReportingManager() != null
            && targetEmployee.getReportingManager().getUser() != null
            && targetEmployee.getReportingManager().getUser().getId().equals(managerUserId);
        boolean isDeptHead = targetEmployee.getDepartment() != null
            && targetEmployee.getDepartment().getDepartmentHead() != null
            && targetEmployee.getDepartment().getDepartmentHead().getId().equals(managerUserId);
        return isDirectReport || isDeptHead;
    }

    private boolean isAdmin(AuthUserPrincipal principal) {
        if (principal == null || principal.getUser() == null) {
            return false;
        }
        Role role = principal.getUser().getRole();
        return role == Role.SUPER_ADMIN || role == Role.HR_ADMIN;
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
