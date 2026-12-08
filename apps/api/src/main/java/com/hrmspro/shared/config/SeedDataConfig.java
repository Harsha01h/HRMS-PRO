package com.hrmspro.shared.config;

import com.hrmspro.modules.attendance.config.AttendanceProperties;
import com.hrmspro.modules.attendance.domain.AttendancePolicy;
import com.hrmspro.modules.attendance.domain.AttendanceRecord;
import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.attendance.repository.AttendancePolicyRepository;
import com.hrmspro.modules.attendance.repository.AttendanceRecordRepository;
import com.hrmspro.modules.attendance.service.AttendanceService;
import com.hrmspro.modules.dashboard.domain.ActivityEvent;
import com.hrmspro.modules.dashboard.domain.ActivityEventType;
import com.hrmspro.modules.dashboard.repository.ActivityEventRepository;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.documents.config.DocumentsProperties;
import com.hrmspro.modules.documents.domain.CategoryType;
import com.hrmspro.modules.documents.domain.Document;
import com.hrmspro.modules.documents.domain.DocumentAuditAction;
import com.hrmspro.modules.documents.domain.DocumentAuditLog;
import com.hrmspro.modules.documents.domain.DocumentCategory;
import com.hrmspro.modules.documents.domain.DocumentStatus;
import com.hrmspro.modules.documents.domain.DocumentVersion;
import com.hrmspro.modules.documents.domain.DocumentVisibility;
import com.hrmspro.modules.documents.repository.DocumentAuditLogRepository;
import com.hrmspro.modules.documents.repository.DocumentCategoryRepository;
import com.hrmspro.modules.documents.repository.DocumentRepository;
import com.hrmspro.modules.documents.repository.DocumentVersionRepository;
import com.hrmspro.modules.documents.service.DocumentStorageService;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.domain.Gender;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.leave.domain.LeaveBalance;
import com.hrmspro.modules.leave.domain.LeaveRequest;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.domain.LeaveType;
import com.hrmspro.modules.leave.repository.LeaveBalanceRepository;
import com.hrmspro.modules.leave.repository.LeaveRequestRepository;
import com.hrmspro.modules.leave.repository.LeaveTypeRepository;
import com.hrmspro.modules.notification.domain.NotificationType;
import com.hrmspro.modules.notification.repository.NotificationRepository;
import com.hrmspro.modules.notification.service.NotificationService;
import com.hrmspro.modules.payroll.config.PayrollProperties;
import com.hrmspro.modules.payroll.domain.CalculationBase;
import com.hrmspro.modules.payroll.domain.CalculationType;
import com.hrmspro.modules.payroll.domain.ComponentType;
import com.hrmspro.modules.payroll.domain.EmployeeSalary;
import com.hrmspro.modules.payroll.domain.PayrollPolicy;
import com.hrmspro.modules.payroll.domain.ProrationBasis;
import com.hrmspro.modules.payroll.domain.SalaryComponent;
import com.hrmspro.modules.payroll.domain.SalaryStructure;
import com.hrmspro.modules.payroll.domain.SalaryStructureComponent;
import com.hrmspro.modules.payroll.repository.EmployeeSalaryRepository;
import com.hrmspro.modules.payroll.repository.PayrollPolicyRepository;
import com.hrmspro.modules.payroll.repository.SalaryComponentRepository;
import com.hrmspro.modules.payroll.repository.SalaryStructureRepository;
import com.hrmspro.modules.recruitment.domain.Candidate;
import com.hrmspro.modules.recruitment.domain.CandidateSource;
import com.hrmspro.modules.recruitment.domain.JobApplication;
import com.hrmspro.modules.recruitment.domain.JobOpening;
import com.hrmspro.modules.recruitment.domain.JobStatus;
import com.hrmspro.modules.recruitment.domain.RecruitmentStage;
import com.hrmspro.modules.recruitment.domain.RecruitmentStageHistory;
import com.hrmspro.modules.recruitment.domain.WorkMode;
import com.hrmspro.modules.recruitment.repository.CandidateRepository;
import com.hrmspro.modules.recruitment.repository.JobApplicationRepository;
import com.hrmspro.modules.recruitment.repository.JobOpeningRepository;
import com.hrmspro.modules.recruitment.repository.RecruitmentStageHistoryRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
@Profile("!prod & !test")
public class SeedDataConfig {

    @Bean
    @Order(1)
    CommandLineRunner seedUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }

            List<User> users = List.of(
                createUser("Riya", "Shah", "superadmin@hrmspro.com", "+91 99999 11111", Role.SUPER_ADMIN, "Executive Office", "Platform Administrator", "EMP-0001", AccountStatus.ACTIVE, passwordEncoder),
                createUser("Kabir", "Mehta", "hradmin@hrmspro.com", "+91 98888 22222", Role.HR_ADMIN, "People Operations", "HR Administrator", "EMP-0002", AccountStatus.ACTIVE, passwordEncoder),
                createUser("Ananya", "Rao", "manager@hrmspro.com", "+91 97777 33333", Role.SENIOR_MANAGER, "Engineering", "Senior Engineering Manager", "EMP-0003", AccountStatus.ACTIVE, passwordEncoder),
                createUser("Dev", "Khanna", "employee@hrmspro.com", "+91 96666 44444", Role.EMPLOYEE, "Finance", "Payroll Analyst", "EMP-0004", AccountStatus.ACTIVE, passwordEncoder)
            );

            userRepository.saveAll(users);
        };
    }

    @Bean
    @Order(2)
    CommandLineRunner seedDepartments(DepartmentRepository departmentRepository, UserRepository userRepository) {
        return args -> {
            if (departmentRepository.count() > 0) {
                return;
            }

            List<Department> departments = List.of(
                createDepartment("Executive Office", "EXEC", "Executive leadership and platform governance.", "superadmin@hrmspro.com", userRepository),
                createDepartment("People Operations", "POPS", "HR operations, employee relations, and talent lifecycle.", "hradmin@hrmspro.com", userRepository),
                createDepartment("Engineering", "ENG", "Product engineering, architecture, and platform delivery.", "manager@hrmspro.com", userRepository),
                createDepartment("Finance", "FIN", "Payroll accounting, budgeting, and financial compliance.", "employee@hrmspro.com", userRepository)
            );

            departmentRepository.saveAll(departments);
        };
    }

    @Bean
    @Order(3)
    CommandLineRunner seedEmployees(
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        DepartmentRepository departmentRepository
    ) {
        return args -> {
            List<User> users = userRepository.findAll();
            Employee superAdminEmp = null;

            for (User user : users) {
                Employee existing = employeeRepository.findWithDetailsByUser_Id(user.getId()).orElse(null);
                if (existing != null) {
                    if (user.getRole() == Role.SUPER_ADMIN) {
                        superAdminEmp = existing;
                    }
                    continue;
                }

                Employee employee = new Employee();
                employee.setUser(user);
                employee.setEmployeeCode(user.getEmployeeId());
                employee.setFirstName(user.getFirstName());
                employee.setLastName(user.getLastName());
                employee.setEmail(user.getEmail());
                employee.setPhoneNumber(user.getPhone());
                employee.setDesignation(user.getDesignation());
                employee.setProfilePhotoUrl(user.getProfilePicture());
                employee.setEmploymentType(EmploymentType.FULL_TIME);
                employee.setEmploymentStatus(
                    user.getStatus() == AccountStatus.SUSPENDED
                        ? EmploymentStatus.INACTIVE
                        : EmploymentStatus.ACTIVE
                );
                employee.setDateOfJoining(LocalDate.of(2025, 1, 15));
                employee.setWorkLocation("Bengaluru HQ");
                employee.setGender(Gender.PREFER_NOT_TO_SAY);
                employee.setSkills(defaultSkillsForRole(user.getRole()));
                departmentRepository.findByDepartmentNameIgnoreCase(user.getDepartment())
                    .ifPresent(employee::setDepartment);

                Employee saved = employeeRepository.save(employee);
                if (user.getRole() == Role.SUPER_ADMIN) {
                    superAdminEmp = saved;
                }
            }

            if (superAdminEmp != null) {
                for (User user : users) {
                    if (user.getRole() == Role.SUPER_ADMIN) {
                        continue;
                    }
                    Employee emp = employeeRepository.findWithDetailsByUser_Id(user.getId()).orElse(null);
                    if (emp != null && emp.getReportingManager() == null && !emp.getId().equals(superAdminEmp.getId())) {
                        emp.setReportingManager(superAdminEmp);
                        employeeRepository.save(emp);
                    }
                }
            }
        };
    }

    private List<String> defaultSkillsForRole(Role role) {
        return switch (role) {
            case SUPER_ADMIN -> List.of("Governance", "Operations", "Leadership");
            case HR_ADMIN -> List.of("People Operations", "Compliance", "Onboarding");
            case SENIOR_MANAGER -> List.of("Engineering Management", "Architecture", "Delivery");
            case EMPLOYEE -> List.of("Payroll Operations", "Financial Analysis");
        };
    }

    private Department createDepartment(
        String name,
        String code,
        String description,
        String headEmail,
        UserRepository userRepository
    ) {
        Department department = new Department();
        department.setDepartmentName(name);
        department.setDepartmentCode(code);
        department.setDescription(description);
        department.setStatus(DepartmentStatus.ACTIVE);
        userRepository.findByEmailIgnoreCase(headEmail)
            .filter(user -> user.getDepartment().equalsIgnoreCase(name))
            .ifPresent(department::setDepartmentHead);
        return department;
    }

    private User createUser(
        String firstName,
        String lastName,
        String email,
        String phone,
        Role role,
        String department,
        String designation,
        String employeeId,
        AccountStatus status,
        PasswordEncoder passwordEncoder
    ) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setRole(role);
        user.setDepartment(department);
        user.setDesignation(designation);
        user.setEmployeeId(employeeId);
        user.setStatus(status);
        user.setPasswordHash(passwordEncoder.encode("ChangeMe123!"));
        return user;
    }

    @Bean
    @Order(4)
    CommandLineRunner seedAttendance(
        AttendancePolicyRepository attendancePolicyRepository,
        AttendanceRecordRepository attendanceRecordRepository,
        EmployeeRepository employeeRepository,
        AttendanceProperties attendanceProperties,
        Clock clock
    ) {
        return args -> {
            AttendancePolicy policy = attendancePolicyRepository.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)
                .orElseGet(() -> {
                    AttendancePolicy created = new AttendancePolicy();
                    created.setPolicyKey(AttendanceService.DEFAULT_POLICY_KEY);
                    created.setTimezone(attendanceProperties.getTimezone());
                    created.setWorkStartTime(attendanceProperties.getWorkStartTime());
                    created.setWorkEndTime(attendanceProperties.getWorkEndTime());
                    created.setGracePeriodMinutes(attendanceProperties.getGracePeriodMinutes());
                    created.setMinFullDayMinutes(attendanceProperties.getMinFullDayMinutes());
                    created.setMinHalfDayMinutes(attendanceProperties.getMinHalfDayMinutes());
                    created.setWeeklyOffDays(new LinkedHashSet<>(attendanceProperties.getWeeklyOffDays()));
                    return attendancePolicyRepository.save(created);
                });

            if (attendanceRecordRepository.count() > 0) {
                return;
            }

            List<Employee> activeEmployees = employeeRepository.findAll().stream()
                .filter(e -> e.getEmploymentStatus() == EmploymentStatus.ACTIVE)
                .toList();
            if (activeEmployees.isEmpty()) {
                return;
            }

            ZoneId zone = ZoneId.of(policy.getTimezone());
            LocalDate today = OffsetDateTime.now(clock).atZoneSameInstant(zone).toLocalDate();
            List<AttendanceRecord> seeded = new ArrayList<>();

            for (Employee employee : activeEmployees) {
                for (int daysAgo = 5; daysAgo >= 1; daysAgo--) {
                    LocalDate date = today.minusDays(daysAgo);
                    AttendanceRecord record = new AttendanceRecord();
                    record.setEmployee(employee);
                    record.setAttendanceDate(date);

                    if (policy.getWeeklyOffDays().contains(date.getDayOfWeek())) {
                        record.setStatus(AttendanceStatus.WEEKLY_OFF);
                        record.setLateMinutes(0);
                        record.setEarlyDepartureMinutes(0);
                        record.setRemarks("Scheduled weekly off.");
                    } else if (daysAgo == 2 && "EMP-0004".equals(employee.getEmployeeCode())) {
                        OffsetDateTime in = ZonedDateTime.of(date, LocalTime.of(9, 55), zone).toOffsetDateTime();
                        OffsetDateTime out = ZonedDateTime.of(date, LocalTime.of(18, 40), zone).toOffsetDateTime();
                        record.setCheckInTime(in);
                        record.setCheckOutTime(out);
                        record.setTotalWorkingMinutes((int) Duration.between(in, out).toMinutes());
                        record.setLateMinutes(25);
                        record.setEarlyDepartureMinutes(0);
                        record.setStatus(AttendanceStatus.LATE);
                        record.setRemarks("Traffic delay.");
                    } else if (daysAgo == 3 && "EMP-0004".equals(employee.getEmployeeCode())) {
                        OffsetDateTime in = ZonedDateTime.of(date, LocalTime.of(9, 32), zone).toOffsetDateTime();
                        OffsetDateTime out = ZonedDateTime.of(date, LocalTime.of(14, 0), zone).toOffsetDateTime();
                        record.setCheckInTime(in);
                        record.setCheckOutTime(out);
                        record.setTotalWorkingMinutes((int) Duration.between(in, out).toMinutes());
                        record.setLateMinutes(0);
                        record.setEarlyDepartureMinutes(270);
                        record.setStatus(AttendanceStatus.HALF_DAY);
                        record.setRemarks("Left early for personal appointment.");
                    } else if (daysAgo == 4 && "EMP-0003".equals(employee.getEmployeeCode())) {
                        record.setStatus(AttendanceStatus.ON_LEAVE);
                        record.setLateMinutes(0);
                        record.setEarlyDepartureMinutes(0);
                        record.setRemarks("Planned leave day.");
                    } else if (daysAgo == 5 && "EMP-0002".equals(employee.getEmployeeCode())) {
                        record.setStatus(AttendanceStatus.ABSENT);
                        record.setLateMinutes(0);
                        record.setEarlyDepartureMinutes(0);
                        record.setRemarks("Unplanned absence.");
                    } else {
                        OffsetDateTime in = ZonedDateTime.of(date, LocalTime.of(9, 25), zone).toOffsetDateTime();
                        OffsetDateTime out = ZonedDateTime.of(date, LocalTime.of(18, 35), zone).toOffsetDateTime();
                        record.setCheckInTime(in);
                        record.setCheckOutTime(out);
                        record.setTotalWorkingMinutes((int) Duration.between(in, out).toMinutes());
                        record.setLateMinutes(0);
                        record.setEarlyDepartureMinutes(0);
                        record.setStatus(AttendanceStatus.PRESENT);
                        record.setRemarks("Regular shift.");
                    }
                    seeded.add(record);
                }
            }

            attendanceRecordRepository.saveAll(seeded);
        };
    }

    @Bean
    @Order(5)
    CommandLineRunner seedLeaves(
        LeaveTypeRepository leaveTypeRepository,
        LeaveBalanceRepository leaveBalanceRepository,
        LeaveRequestRepository leaveRequestRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        AttendancePolicyRepository attendancePolicyRepository,
        Clock clock
    ) {
        return args -> {
            List<LeaveType> types;
            if (leaveTypeRepository.count() == 0) {
                types = leaveTypeRepository.saveAll(List.of(
                    buildLeaveType("Casual Leave", "CASUAL", "Short planned personal breaks and errands.", "12.0", 5, true, true),
                    buildLeaveType("Sick Leave", "SICK", "Medical recovery, checkups, and health rest.", "10.0", 7, true, true),
                    buildLeaveType("Earned Leave", "EARNED", "Accrued annual vacation and planned time off.", "18.0", 15, true, false),
                    buildLeaveType("Unpaid Leave", "UNPAID", "Extended leave without pay upon exhaustion of paid quotas.", "30.0", 30, false, true)
                ));
            } else {
                types = leaveTypeRepository.findAllByOrderByNameAsc();
            }

            String tz = attendancePolicyRepository.findByPolicyKey(AttendanceService.DEFAULT_POLICY_KEY)
                .map(AttendancePolicy::getTimezone)
                .orElse("Asia/Kolkata");
            LocalDate today = OffsetDateTime.now(clock).atZoneSameInstant(ZoneId.of(tz)).toLocalDate();
            int year = today.getYear();

            List<Employee> activeEmployees = employeeRepository.findAll().stream()
                .filter(e -> e.getEmploymentStatus() == EmploymentStatus.ACTIVE)
                .toList();

            for (Employee employee : activeEmployees) {
                for (LeaveType type : types) {
                    if (!type.isActive()) {
                        continue;
                    }
                    if (leaveBalanceRepository.findByEmployee_IdAndLeaveType_IdAndYear(employee.getId(), type.getId(), year).isEmpty()) {
                        LeaveBalance balance = new LeaveBalance();
                        balance.setEmployee(employee);
                        balance.setLeaveType(type);
                        balance.setYear(year);
                        balance.setAllocatedDays(type.getDefaultAnnualAllowance());
                        balance.setUsedDays(BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));
                        balance.setPendingDays(BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP));
                        balance.recalculateRemaining();
                        leaveBalanceRepository.save(balance);
                    }
                }
            }

            if (leaveRequestRepository.count() > 0 || activeEmployees.isEmpty()) {
                return;
            }

            LeaveType casual = types.stream().filter(t -> "CASUAL".equalsIgnoreCase(t.getCode())).findFirst().orElse(null);
            LeaveType earned = types.stream().filter(t -> "EARNED".equalsIgnoreCase(t.getCode())).findFirst().orElse(null);
            LeaveType sick = types.stream().filter(t -> "SICK".equalsIgnoreCase(t.getCode())).findFirst().orElse(null);

            User superAdmin = userRepository.findByEmailIgnoreCase("superadmin@hrmspro.com").orElse(null);
            User hrAdmin = userRepository.findByEmailIgnoreCase("hradmin@hrmspro.com").orElse(null);

            Employee devEmp = activeEmployees.stream().filter(e -> "EMP-0004".equals(e.getEmployeeCode())).findFirst().orElse(null);
            Employee mgrEmp = activeEmployees.stream().filter(e -> "EMP-0003".equals(e.getEmployeeCode())).findFirst().orElse(null);
            Employee hrEmp = activeEmployees.stream().filter(e -> "EMP-0002".equals(e.getEmployeeCode())).findFirst().orElse(null);

            if (devEmp != null && casual != null) {
                LocalDate start = today.plusDays(7);
                LocalDate end = today.plusDays(8);
                LeaveRequest pending = new LeaveRequest();
                pending.setEmployee(devEmp);
                pending.setLeaveType(casual);
                pending.setStartDate(start);
                pending.setEndDate(end);
                pending.setTotalDays(new BigDecimal("2.0"));
                pending.setHalfDay(false);
                pending.setReason("Family event out of town.");
                pending.setStatus(LeaveStatus.PENDING);
                leaveRequestRepository.save(pending);

                leaveBalanceRepository.findByEmployee_IdAndLeaveType_IdAndYear(devEmp.getId(), casual.getId(), start.getYear())
                    .ifPresent(b -> {
                        b.setPendingDays(b.getPendingDays().add(new BigDecimal("2.0")));
                        leaveBalanceRepository.save(b);
                    });
            }

            if (mgrEmp != null && earned != null) {
                LocalDate leaveDay = today.minusDays(4);
                LeaveRequest approved = new LeaveRequest();
                approved.setEmployee(mgrEmp);
                approved.setLeaveType(earned);
                approved.setStartDate(leaveDay);
                approved.setEndDate(leaveDay);
                approved.setTotalDays(new BigDecimal("1.0"));
                approved.setHalfDay(false);
                approved.setReason("Scheduled personal time off.");
                approved.setStatus(LeaveStatus.APPROVED);
                approved.setReviewedBy(superAdmin);
                approved.setReviewedAt(OffsetDateTime.now(clock).minusDays(5));
                approved.setReviewerComments("Approved ahead of sprint cycle.");
                leaveRequestRepository.save(approved);

                leaveBalanceRepository.findByEmployee_IdAndLeaveType_IdAndYear(mgrEmp.getId(), earned.getId(), leaveDay.getYear())
                    .ifPresent(b -> {
                        b.setUsedDays(b.getUsedDays().add(new BigDecimal("1.0")));
                        leaveBalanceRepository.save(b);
                    });
            }

            if (hrEmp != null && sick != null) {
                LocalDate start = today.plusDays(14);
                LeaveRequest rejected = new LeaveRequest();
                rejected.setEmployee(hrEmp);
                rejected.setLeaveType(sick);
                rejected.setStartDate(start);
                rejected.setEndDate(start);
                rejected.setTotalDays(new BigDecimal("1.0"));
                rejected.setHalfDay(false);
                rejected.setReason("Routine checkup reschedule.");
                rejected.setStatus(LeaveStatus.REJECTED);
                rejected.setReviewedBy(superAdmin != null ? superAdmin : hrAdmin);
                rejected.setReviewedAt(OffsetDateTime.now(clock).minusDays(1));
                rejected.setReviewerComments("Please reschedule outside monthly audit window.");
                leaveRequestRepository.save(rejected);
            }
        };
    }

    private LeaveType buildLeaveType(
        String name,
        String code,
        String description,
        String annualAllowance,
        Integer maxConsecutive,
        boolean paid,
        boolean halfDayAllowed
    ) {
        LeaveType type = new LeaveType();
        type.setName(name);
        type.setCode(code);
        type.setDescription(description);
        type.setDefaultAnnualAllowance(new BigDecimal(annualAllowance));
        type.setMaximumConsecutiveDays(maxConsecutive);
        type.setPaid(paid);
        type.setHalfDayAllowed(halfDayAllowed);
        type.setActive(true);
        return type;
    }

    @Bean
    @Order(6)
    CommandLineRunner seedActivityAndNotifications(
        TransactionTemplate transactionTemplate,
        ActivityEventRepository activityEventRepository,
        NotificationRepository notificationRepository,
        NotificationService notificationService,
        DepartmentRepository departmentRepository,
        EmployeeRepository employeeRepository,
        LeaveRequestRepository leaveRequestRepository,
        UserRepository userRepository
    ) {
        return args -> transactionTemplate.executeWithoutResult(status -> {
            if (activityEventRepository.count() == 0) {
                for (Department dept : departmentRepository.findAll()) {
                    ActivityEvent ev = new ActivityEvent();
                    ev.setEventType(ActivityEventType.DEPARTMENT_CREATED);
                    ev.setTitle("Department initialized");
                    ev.setDescription(dept.getDepartmentName() + " (" + dept.getDepartmentCode() + ") is active.");
                    ev.setActorName("Platform Governance");
                    ev.setDepartmentId(dept.getId());
                    ev.setRelatedEntityType("DEPARTMENT");
                    ev.setRelatedEntityId(dept.getId());
                    ev.setActionUrl("/departments");
                    ev.setDeduplicationKey("seed:dept:" + dept.getId());
                    ev.setOccurredAt(dept.getCreatedAt());
                    activityEventRepository.save(ev);
                }

                for (Employee emp : employeeRepository.findAll()) {
                    ActivityEvent ev = new ActivityEvent();
                    ev.setEventType(ActivityEventType.EMPLOYEE_CREATED);
                    ev.setTitle("Employee profile active");
                    ev.setDescription(emp.getFirstName() + " " + emp.getLastName() + " (" + emp.getEmployeeCode() + ") onboarded.");
                    ev.setActorName("HR Operations");
                    ev.setTargetEmployeeId(emp.getId());
                    ev.setDepartmentId(emp.getDepartment() != null ? emp.getDepartment().getId() : null);
                    ev.setRelatedEntityType("EMPLOYEE");
                    ev.setRelatedEntityId(emp.getId());
                    ev.setActionUrl("/employees");
                    ev.setDeduplicationKey("seed:emp:" + emp.getId());
                    ev.setOccurredAt(emp.getCreatedAt());
                    activityEventRepository.save(ev);
                }

                for (LeaveRequest lr : leaveRequestRepository.findAll()) {
                    Employee emp = lr.getEmployee();
                    ActivityEvent ev = new ActivityEvent();
                    ActivityEventType evType = switch (lr.getStatus()) {
                        case APPROVED -> ActivityEventType.LEAVE_APPROVED;
                        case REJECTED -> ActivityEventType.LEAVE_REJECTED;
                        case CANCELLED -> ActivityEventType.LEAVE_CANCELLED;
                        case PENDING -> ActivityEventType.LEAVE_REQUESTED;
                    };
                    ev.setEventType(evType);
                    ev.setTitle("Leave request " + lr.getStatus().name().toLowerCase());
                    ev.setDescription(emp.getFirstName() + " " + emp.getLastName() + " (" + emp.getEmployeeCode()
                        + ") • " + lr.getLeaveType().getName() + " (" + lr.getStartDate() + " to " + lr.getEndDate() + ").");
                    ev.setActorName(lr.getReviewedBy() != null
                        ? (lr.getReviewedBy().getFirstName() + " " + lr.getReviewedBy().getLastName()).trim()
                        : (emp.getFirstName() + " " + emp.getLastName()).trim());
                    ev.setTargetEmployeeId(emp.getId());
                    ev.setDepartmentId(emp.getDepartment() != null ? emp.getDepartment().getId() : null);
                    ev.setRelatedEntityType("LEAVE");
                    ev.setRelatedEntityId(lr.getId());
                    ev.setActionUrl("/leave");
                    ev.setDeduplicationKey("seed:leave:" + lr.getId() + ":" + lr.getStatus());
                    ev.setOccurredAt(lr.getReviewedAt() != null ? lr.getReviewedAt() : lr.getCreatedAt());
                    activityEventRepository.save(ev);
                }
            }

            if (notificationRepository.count() == 0) {
                List<User> hrUsers = userRepository.findByRoleInAndStatus(
                    List.of(Role.HR_ADMIN, Role.SUPER_ADMIN),
                    AccountStatus.ACTIVE
                );
                for (LeaveRequest lr : leaveRequestRepository.findAll()) {
                    if (lr.getStatus() == LeaveStatus.PENDING) {
                        Employee emp = lr.getEmployee();
                        for (User admin : hrUsers) {
                            notificationService.createNotificationIfAbsent(
                                admin,
                                "Pending leave approval",
                                emp.getFirstName() + " " + emp.getLastName() + " (" + emp.getEmployeeCode()
                                    + ") requested " + lr.getLeaveType().getName()
                                    + " (" + lr.getStartDate() + " to " + lr.getEndDate() + ").",
                                NotificationType.LEAVE_REQUESTED,
                                "LEAVE",
                                lr.getId(),
                                "/leave",
                                "seed:notif:leave-pending:" + lr.getId()
                            );
                        }
                    } else if (lr.getStatus() == LeaveStatus.APPROVED && lr.getEmployee().getUser() != null) {
                        User owner = lr.getEmployee().getUser();
                        notificationService.createNotificationIfAbsent(
                            owner,
                            "Leave request approved",
                            "Your " + lr.getLeaveType().getName() + " for " + lr.getStartDate() + " was approved.",
                            NotificationType.LEAVE_APPROVED,
                            "LEAVE",
                            lr.getId(),
                            owner.getRole() == Role.SENIOR_MANAGER ? "/leave-approval" : "/leave",
                            "seed:notif:leave-approved:" + lr.getId()
                        );
                    }
                }
            }
        });
    }

    @Bean
    @Order(7)
    CommandLineRunner seedPayroll(
        TransactionTemplate transactionTemplate,
        PayrollProperties payrollProperties,
        PayrollPolicyRepository payrollPolicyRepository,
        SalaryComponentRepository salaryComponentRepository,
        SalaryStructureRepository salaryStructureRepository,
        EmployeeSalaryRepository employeeSalaryRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository
    ) {
        return args -> transactionTemplate.executeWithoutResult(status -> {
            if (payrollPolicyRepository.findByCode("DEFAULT").isEmpty()) {
                PayrollPolicy policy = new PayrollPolicy();
                policy.setCode("DEFAULT");
                policy.setCurrencyCode(payrollProperties.getCurrencyCode());
                policy.setProrationBasis(ProrationBasis.CALENDAR_DAYS);
                policy.setTreatMissingAttendanceAsAbsent(false);
                policy.setAutoPublishPayslipsOnFinalize(true);
                policy.setEnableLateDeduction(false);
                policy.setLateThresholdDays(3);
                policy.setLatePenaltyFractionPerUnit(new BigDecimal("0.50"));
                policy.setEnableOvertimePay(false);
                policy.setOvertimeMultiplier(new BigDecimal("1.50"));
                policy.setCompanyDisplayName(payrollProperties.getCompanyDisplayName());
                payrollPolicyRepository.save(policy);
            }

            if (salaryComponentRepository.count() == 0) {
                SalaryComponent basic = createSalaryComp("BASIC", "Basic Salary", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.MONTHLY_GROSS, "50.00", true, true, false, 1, "Core fixed base portion of gross compensation.");
                SalaryComponent hra = createSalaryComp("HRA", "House Rent Allowance", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.BASIC, "40.00", true, true, false, 2, "Housing allowance computed as 40% of Basic Salary.");
                SalaryComponent special = createSalaryComp("SPECIAL", "Special Allowance", ComponentType.EARNING, CalculationType.PERCENTAGE, CalculationBase.MONTHLY_GROSS, "30.00", true, true, false, 3, "Flexible allowance balancing monthly gross.");
                SalaryComponent pfEmp = createSalaryComp("PF_EMP", "Provident Fund (Employee)", ComponentType.DEDUCTION, CalculationType.PERCENTAGE, CalculationBase.BASIC, "12.00", true, false, true, 4, "Employee retirement contribution template.");
                SalaryComponent pt = createSalaryComp("PT", "Professional Tax", ComponentType.DEDUCTION, CalculationType.FIXED, CalculationBase.NONE, "200.00", false, false, true, 5, "Configured fixed state professional deduction template.");
                SalaryComponent pfEmpr = createSalaryComp("PF_EMPR", "Provident Fund (Employer)", ComponentType.EMPLOYER_CONTRIBUTION, CalculationType.PERCENTAGE, CalculationBase.BASIC, "12.00", true, false, true, 6, "Employer contribution shown separately on payslips.");
                salaryComponentRepository.saveAll(List.of(basic, hra, special, pfEmp, pt, pfEmpr));
            }

            if (salaryStructureRepository.count() == 0) {
                User superAdmin = userRepository.findByEmailIgnoreCase("superadmin@hrmspro.com").orElse(null);
                List<SalaryComponent> comps = salaryComponentRepository.findAllByOrderByDisplayOrderAscNameAsc();
                SalaryStructure std = new SalaryStructure();
                std.setCode("STD_SALARIED");
                std.setName("Standard Salaried Structure");
                std.setDescription("Balanced 50% Basic, 20% HRA, 30% Special Allowance structure with configurable PF & PT templates.");
                std.setActive(true);
                std.setCreatedBy(superAdmin);

                for (SalaryComponent comp : comps) {
                    SalaryStructureComponent line = new SalaryStructureComponent();
                    line.setSalaryStructure(std);
                    line.setSalaryComponent(comp);
                    line.setAmountOrPercentage(comp.getDefaultValue());
                    line.setProratable(comp.isProratable());
                    line.setDisplayOrder(comp.getDisplayOrder());
                    std.getComponents().add(line);
                }
                salaryStructureRepository.save(std);
            }

            if (employeeSalaryRepository.count() == 0) {
                SalaryStructure structure = salaryStructureRepository.findWithComponentsByCodeIgnoreCase("STD_SALARIED")
                    .orElse(null);
                if (structure == null) {
                    return;
                }
                User hrAdmin = userRepository.findByEmailIgnoreCase("hradmin@hrmspro.com").orElse(null);
                java.util.Map<String, BigDecimal> seedGrossByCode = java.util.Map.of(
                    "EMP-0001", new BigDecimal("140000.00"),
                    "EMP-0002", new BigDecimal("95000.00"),
                    "EMP-0003", new BigDecimal("115000.00"),
                    "EMP-0004", new BigDecimal("65000.00")
                );
                for (Employee emp : employeeRepository.findAll()) {
                    if (emp.getEmploymentStatus() != EmploymentStatus.ACTIVE) {
                        continue;
                    }
                    BigDecimal gross = seedGrossByCode.getOrDefault(emp.getEmployeeCode(), new BigDecimal("60000.00"));
                    EmployeeSalary es = new EmployeeSalary();
                    es.setEmployee(emp);
                    es.setSalaryStructure(structure);
                    es.setMonthlyGross(gross);
                    es.setEffectiveFrom(LocalDate.of(2026, 1, 1));
                    es.setCurrencyCode(payrollProperties.getCurrencyCode());
                    es.setRevisionReason("Initial baseline compensation setup");
                    es.setCreatedBy(hrAdmin);
                    employeeSalaryRepository.save(es);
                }
            }
        });
    }

    private SalaryComponent createSalaryComp(
        String code,
        String name,
        ComponentType type,
        CalculationType calcType,
        CalculationBase calcBase,
        String val,
        boolean proratable,
        boolean taxable,
        boolean statutory,
        int order,
        String description
    ) {
        SalaryComponent c = new SalaryComponent();
        c.setCode(code);
        c.setName(name);
        c.setComponentType(type);
        c.setCalculationType(calcType);
        c.setCalculationBase(calcBase);
        c.setDefaultValue(new BigDecimal(val));
        c.setProratable(proratable);
        c.setTaxable(taxable);
        c.setStatutory(statutory);
        c.setActive(true);
        c.setDisplayOrder(order);
        c.setDescription(description);
        return c;
    }

    @Bean
    @Order(8)
    CommandLineRunner seedRecruitment(
        TransactionTemplate transactionTemplate,
        JobOpeningRepository jobOpeningRepository,
        CandidateRepository candidateRepository,
        JobApplicationRepository jobApplicationRepository,
        RecruitmentStageHistoryRepository stageHistoryRepository,
        DepartmentRepository departmentRepository,
        EmployeeRepository employeeRepository,
        UserRepository userRepository
    ) {
        return args -> transactionTemplate.executeWithoutResult(status -> {
            if (jobOpeningRepository.count() > 0) {
                return;
            }
            Department eng = departmentRepository.findByDepartmentNameIgnoreCase("Engineering").orElse(null);
            Department pops = departmentRepository.findByDepartmentNameIgnoreCase("People Operations").orElse(null);
            if (eng == null || pops == null) {
                return;
            }
            User hrAdmin = userRepository.findByEmailIgnoreCase("hradmin@hrmspro.com").orElse(null);
            Employee mgrEmp = employeeRepository.findAll().stream()
                .filter(e -> "EMP-0003".equals(e.getEmployeeCode())).findFirst().orElse(null);
            Employee hrEmp = employeeRepository.findAll().stream()
                .filter(e -> "EMP-0002".equals(e.getEmployeeCode())).findFirst().orElse(null);

            JobOpening engJob = new JobOpening();
            engJob.setJobCode("REQ-2026-001");
            engJob.setJobTitle("Senior Platform Engineer");
            engJob.setDepartment(eng);
            engJob.setDesignation("Senior Software Engineer");
            engJob.setEmploymentType(EmploymentType.FULL_TIME);
            engJob.setWorkLocation("Bengaluru / Remote");
            engJob.setWorkMode(WorkMode.HYBRID);
            engJob.setNumberOfVacancies(2);
            engJob.setFilledVacancies(0);
            engJob.setMinimumExperience(new BigDecimal("4.0"));
            engJob.setMaximumExperience(new BigDecimal("8.0"));
            engJob.setRequiredSkills("Java, Spring Boot, PostgreSQL, React, TypeScript");
            engJob.setQualifications("B.Tech / B.E. in Computer Science or equivalent practical experience.");
            engJob.setJobDescription("Build scalable core enterprise HRMS APIs, distributed PostgreSQL persistence, and React dashboards.");
            engJob.setResponsibilities("Design backend microservices, enforce strict security & data correctness, mentor engineers.");
            engJob.setSalaryRangeMinimum(new BigDecimal("1800000.00"));
            engJob.setSalaryRangeMaximum(new BigDecimal("2600000.00"));
            engJob.setCurrency("INR");
            engJob.setHiringManager(mgrEmp);
            engJob.setRecruiter(hrEmp);
            engJob.setApplicationDeadline(LocalDate.now().plusDays(45));
            engJob.setStatus(JobStatus.OPEN);
            engJob.setPublishedAt(OffsetDateTime.now().minusDays(4));
            engJob.setCreatedBy(hrAdmin);

            JobOpening hrJob = new JobOpening();
            hrJob.setJobCode("REQ-2026-002");
            hrJob.setJobTitle("Talent Acquisition Partner");
            hrJob.setDepartment(pops);
            hrJob.setDesignation("Talent Partner");
            hrJob.setEmploymentType(EmploymentType.FULL_TIME);
            hrJob.setWorkLocation("Mumbai HQ");
            hrJob.setWorkMode(WorkMode.ONSITE);
            hrJob.setNumberOfVacancies(1);
            hrJob.setFilledVacancies(0);
            hrJob.setMinimumExperience(new BigDecimal("2.0"));
            hrJob.setMaximumExperience(new BigDecimal("5.0"));
            hrJob.setRequiredSkills("Technical Recruiting, Stakeholder Management, ATS Workflows");
            hrJob.setQualifications("Bachelor degree or MBA in HR.");
            hrJob.setJobDescription("Manage full-cycle hiring, panel coordination, and candidate experience.");
            hrJob.setResponsibilities("Source candidates, calibrate interviews, prepare approved employment offers.");
            hrJob.setSalaryRangeMinimum(new BigDecimal("900000.00"));
            hrJob.setSalaryRangeMaximum(new BigDecimal("1350000.00"));
            hrJob.setCurrency("INR");
            hrJob.setHiringManager(hrEmp);
            hrJob.setRecruiter(hrEmp);
            hrJob.setApplicationDeadline(LocalDate.now().plusDays(30));
            hrJob.setStatus(JobStatus.OPEN);
            hrJob.setPublishedAt(OffsetDateTime.now().minusDays(2));
            hrJob.setCreatedBy(hrAdmin);

            jobOpeningRepository.saveAll(List.of(engJob, hrJob));

            Candidate c1 = new Candidate();
            c1.setCandidateCode("CAN-0001");
            c1.setFirstName("Aarav");
            c1.setLastName("Kulkarni");
            c1.setEmail("aarav.kulkarni@example.com");
            c1.setPhone("+91 98111 22334");
            c1.setCurrentLocation("Pune, IN");
            c1.setCurrentCompany("FinStack Systems");
            c1.setCurrentDesignation("Software Engineer II");
            c1.setTotalExperience(new BigDecimal("5.0"));
            c1.setRelevantExperience(new BigDecimal("4.5"));
            c1.setSkills("Java, Spring Boot, PostgreSQL, Docker");
            c1.setQualifications("B.E. Computer Engineering");
            c1.setNoticePeriodDays(30);
            c1.setExpectedSalary(new BigDecimal("2100000.00"));
            c1.setCurrency("INR");
            c1.setSource(CandidateSource.LINKEDIN);
            c1.setArchived(false);

            Candidate c2 = new Candidate();
            c2.setCandidateCode("CAN-0002");
            c2.setFirstName("Neha");
            c2.setLastName("Sharma");
            c2.setEmail("neha.sharma@example.com");
            c2.setPhone("+91 98222 33445");
            c2.setCurrentLocation("Bengaluru, IN");
            c2.setCurrentCompany("CloudMesh Solutions");
            c2.setCurrentDesignation("Full Stack Developer");
            c2.setTotalExperience(new BigDecimal("4.0"));
            c2.setRelevantExperience(new BigDecimal("3.5"));
            c2.setSkills("React, TypeScript, Spring Boot, SQL");
            c2.setQualifications("B.Tech Information Technology");
            c2.setNoticePeriodDays(15);
            c2.setExpectedSalary(new BigDecimal("1950000.00"));
            c2.setCurrency("INR");
            c2.setSource(CandidateSource.REFERRAL);
            c2.setArchived(false);

            candidateRepository.saveAll(List.of(c1, c2));

            JobApplication app1 = new JobApplication();
            app1.setCandidate(c1);
            app1.setJobOpening(engJob);
            app1.setApplicationDate(LocalDate.now().minusDays(3));
            app1.setCurrentStage(RecruitmentStage.SCREENING);
            app1.setAssignedRecruiter(hrEmp);
            app1.setScreeningNotes("Strong Spring Boot and PostgreSQL background.");

            JobApplication app2 = new JobApplication();
            app2.setCandidate(c2);
            app2.setJobOpening(engJob);
            app2.setApplicationDate(LocalDate.now().minusDays(2));
            app2.setCurrentStage(RecruitmentStage.SHORTLISTED);
            app2.setAssignedRecruiter(hrEmp);
            app2.setScreeningNotes("Full-stack React + Java match shortlisted for panel round.");

            jobApplicationRepository.saveAll(List.of(app1, app2));

            RecruitmentStageHistory h1 = new RecruitmentStageHistory();
            h1.setJobApplication(app1);
            h1.setPreviousStage(RecruitmentStage.APPLIED);
            h1.setNewStage(RecruitmentStage.SCREENING);
            h1.setChangedBy(hrAdmin);
            h1.setReason("Initial resume screening started");

            RecruitmentStageHistory h2 = new RecruitmentStageHistory();
            h2.setJobApplication(app2);
            h2.setPreviousStage(RecruitmentStage.SCREENING);
            h2.setNewStage(RecruitmentStage.SHORTLISTED);
            h2.setChangedBy(hrAdmin);
            h2.setReason("Shortlisted for technical evaluation");

            stageHistoryRepository.saveAll(List.of(h1, h2));
        });
    }

    @Bean
    @Order(9)
    CommandLineRunner seedDocuments(
        TransactionTemplate transactionTemplate,
        DocumentCategoryRepository categoryRepository,
        DocumentRepository documentRepository,
        DocumentVersionRepository versionRepository,
        DocumentAuditLogRepository auditLogRepository,
        DocumentStorageService storageService,
        UserRepository userRepository,
        DocumentsProperties documentsProperties
    ) {
        return args -> transactionTemplate.executeWithoutResult(txStatus -> {
            if (categoryRepository.count() == 0) {
                List<DocumentCategory> categories = new ArrayList<>();
                categories.add(createDocCategory("EMP_RESUME", "Employee Resume / CV", CategoryType.EMPLOYEE, "Curriculum vitae submitted during onboarding.", false, true, false, "PDF,DOCX", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("EMP_ID_PROOF", "Identity Proof (Policy Optional)", CategoryType.EMPLOYEE, "Optional identity document where permitted by company policy. Never mandatory by default.", false, true, true, "PDF,JPEG,PNG", documentsProperties.getMaxFileSizeBytes(), true));
                categories.add(createDocCategory("EMP_ADDRESS_PROOF", "Address Proof", CategoryType.EMPLOYEE, "Verified residential address confirmation.", false, true, false, "PDF,JPEG,PNG", documentsProperties.getMaxFileSizeBytes(), true));
                categories.add(createDocCategory("EMP_EDU_CERT", "Educational Certificates", CategoryType.EMPLOYEE, "Academic degree and qualification records.", false, true, false, "PDF,JPEG,PNG", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("EMP_EXP_CERT", "Experience Letters", CategoryType.EMPLOYEE, "Previous employment relieving and experience certificates.", false, true, false, "PDF,DOCX,JPEG,PNG", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("EMP_JOINING_PACK", "Joining & Onboarding Pack", CategoryType.EMPLOYEE, "Required signed employment handbook & joining checklist.", true, true, false, "PDF,DOCX", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("EMP_WORK_AUTH", "Work Authorization / Permit", CategoryType.EMPLOYEE, "Time-bound work permit or visa document with expiry tracking.", false, true, true, "PDF,JPEG,PNG", documentsProperties.getMaxFileSizeBytes(), true));
                categories.add(createDocCategory("EMP_CERT", "Professional Certifications", CategoryType.EMPLOYEE, "Technical and domain accreditation certificates.", false, false, true, "PDF,JPEG,PNG", documentsProperties.getMaxFileSizeBytes(), false));

                categories.add(createDocCategory("COMP_HANDBOOK", "Employee Handbook", CategoryType.COMPANY, "Official HRMS Pro Employee Handbook and workplace guidelines.", false, false, false, "PDF,DOCX", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("COMP_HR_POLICY", "HR & Leave Policies", CategoryType.COMPANY, "Company leave, attendance, and workplace HR policies.", false, false, false, "PDF,DOCX", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("COMP_IT_SEC", "IT & Security Policy", CategoryType.COMPANY, "Acceptable use, device encryption, and data protection standards.", false, false, false, "PDF,DOCX", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("COMP_CIRCULAR", "Company Circulars & Calendar", CategoryType.COMPANY, "Annual holiday schedules, notices, and standard forms.", false, false, false, "PDF,DOCX,XLSX", documentsProperties.getMaxFileSizeBytes(), false));

                categories.add(createDocCategory("REC_RESUME", "Candidate Resume", CategoryType.RECRUITMENT, "Applicant resume managed through Recruitment ATS.", false, false, false, "PDF,DOCX", documentsProperties.getMaxFileSizeBytes(), false));
                categories.add(createDocCategory("REC_OFFER", "Approved Offer Letter", CategoryType.RECRUITMENT, "Official offer letters issued to selected candidates.", false, false, false, "PDF", documentsProperties.getMaxFileSizeBytes(), true));

                categories.add(createDocCategory("PAY_PAYSLIP", "Published Payslips", CategoryType.PAYROLL, "Monthly salary payslip statements.", false, false, false, "PDF", documentsProperties.getMaxFileSizeBytes(), true));
                categories.add(createDocCategory("PAY_TAX", "Tax & Compensation Docs", CategoryType.PAYROLL, "Salary revision letters and tax computation statements.", false, false, false, "PDF,XLSX", documentsProperties.getMaxFileSizeBytes(), true));

                categoryRepository.saveAll(categories);
            }

            if (documentRepository.count() == 0) {
                User hrAdmin = userRepository.findByEmailIgnoreCase("hradmin@hrmspro.com").orElse(null);
                DocumentCategory handbookCat = categoryRepository.findByCodeIgnoreCase("COMP_HANDBOOK").orElse(null);
                if (hrAdmin != null && handbookCat != null) {
                    byte[] samplePdfBytes = buildSeedPdfBytes("HRMS Pro Employee Handbook 2026", "Welcome to HRMS Pro. Please review workplace policies, working hours, leave entitlements, and data security obligations.");
                    DocumentStorageService.StoredDocumentFile stored = storageService.storeBytes(
                        "HRMS_Pro_Employee_Handbook_2026.pdf",
                        "application/pdf",
                        samplePdfBytes
                    );

                    Document doc = new Document();
                    doc.setDocumentCode("DOC-2026-0001");
                    doc.setTitle("HRMS Pro Employee Handbook 2026");
                    doc.setDescription("Official company-wide workplace handbook and conduct reference.");
                    doc.setCategory(handbookCat);
                    doc.setUploadedBy(hrAdmin);
                    doc.setCurrentVersion(1);
                    doc.setVisibility(DocumentVisibility.COMPANY_WIDE);
                    doc.setStatus(DocumentStatus.VERIFIED);
                    doc.setLastVerificationStatus(DocumentStatus.VERIFIED);
                    doc.setIssueDate(LocalDate.of(2026, 1, 1));
                    doc.setVerifiedBy(hrAdmin);
                    doc.setVerifiedAt(OffsetDateTime.now().minusDays(5));
                    doc.setVerifiedVersionNumber(1);
                    doc.setPublished(true);
                    doc.setPublishedAt(OffsetDateTime.now().minusDays(5));
                    doc.setRequiresAcknowledgment(true);
                    doc.setAcknowledgmentVersionRequired(1);
                    Document savedDoc = documentRepository.save(doc);

                    DocumentVersion v1 = new DocumentVersion();
                    v1.setDocument(savedDoc);
                    v1.setVersionNumber(1);
                    v1.setOriginalFileName(stored.originalFileName());
                    v1.setInternalStorageKey(stored.internalStorageKey());
                    v1.setContentType(stored.contentType());
                    v1.setFileSize(stored.fileSize());
                    v1.setChecksum(stored.checksum());
                    v1.setScanNote(stored.scanNote());
                    v1.setUploadedBy(hrAdmin);
                    v1.setUploadDate(OffsetDateTime.now().minusDays(5));
                    v1.setChangeReason("Initial published company handbook");
                    versionRepository.save(v1);

                    DocumentAuditLog audit = new DocumentAuditLog();
                    audit.setDocument(savedDoc);
                    audit.setAction(DocumentAuditAction.PUBLISHED);
                    audit.setPerformedBy(hrAdmin);
                    audit.setPerformedAt(OffsetDateTime.now().minusDays(5));
                    audit.setReason("Initial handbook seeded and published");
                    audit.setRelevantMetadata("version=1");
                    auditLogRepository.save(audit);
                }
            }
        });
    }

    private DocumentCategory createDocCategory(
        String code,
        String name,
        CategoryType type,
        String description,
        boolean required,
        boolean requiresVerification,
        boolean requiresExpiry,
        String allowedFileTypes,
        long maxFileSize,
        boolean sensitive
    ) {
        DocumentCategory cat = new DocumentCategory();
        cat.setCode(code);
        cat.setName(name);
        cat.setCategoryType(type);
        cat.setDescription(description);
        cat.setRequired(required);
        cat.setRequiresVerification(requiresVerification);
        cat.setRequiresExpiryDate(requiresExpiry);
        cat.setAllowedFileTypes(allowedFileTypes);
        cat.setMaximumFileSize(maxFileSize);
        cat.setActive(true);
        cat.setSensitive(sensitive);
        return cat;
    }

    private byte[] buildSeedPdfBytes(String heading, String body) {
        try (org.apache.pdfbox.pdmodel.PDDocument pdf = new org.apache.pdfbox.pdmodel.PDDocument();
             java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            org.apache.pdfbox.pdmodel.PDPage page = new org.apache.pdfbox.pdmodel.PDPage();
            pdf.addPage(page);
            try (org.apache.pdfbox.pdmodel.PDPageContentStream cs = new org.apache.pdfbox.pdmodel.PDPageContentStream(pdf, page)) {
                cs.beginText();
                cs.setFont(new org.apache.pdfbox.pdmodel.font.PDType1Font(org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName.HELVETICA_BOLD), 16);
                cs.newLineAtOffset(50, 720);
                cs.showText(heading);
                cs.endText();

                cs.beginText();
                cs.setFont(new org.apache.pdfbox.pdmodel.font.PDType1Font(org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName.HELVETICA), 11);
                cs.newLineAtOffset(50, 690);
                cs.showText(body);
                cs.endText();
            }
            pdf.save(out);
            return out.toByteArray();
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Unable to generate seed PDF bytes.", ex);
        }
    }
}

