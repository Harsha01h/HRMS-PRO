package com.hrmspro.modules.employee.service;

import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.domain.Gender;
import com.hrmspro.modules.employee.dto.CreateEmployeeRequest;
import com.hrmspro.modules.employee.dto.EmployeeProfileResponse;
import com.hrmspro.modules.employee.dto.EmployeeResponse;
import com.hrmspro.modules.employee.dto.UpdateEmployeeRequest;
import com.hrmspro.modules.employee.dto.UpdateEmployeeStatusRequest;
import com.hrmspro.modules.employee.dto.UpdateSelfProfileRequest;
import com.hrmspro.modules.employee.mapper.EmployeeMapper;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.user.domain.AccountStatus;
import com.hrmspro.modules.user.domain.Role;
import com.hrmspro.modules.user.domain.User;
import com.hrmspro.modules.user.repository.UserRepository;
import com.hrmspro.shared.events.EmployeeCreatedEvent;
import com.hrmspro.shared.events.EmployeeStatusChangedEvent;
import com.hrmspro.shared.exception.ApiException;
import com.hrmspro.shared.security.AuthUserPrincipal;
import com.hrmspro.shared.security.SecurityActorResolver;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EmployeeService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("name", "employeeCode", "dateOfJoining", "createdAt");
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_MANAGER_DEPTH = 25;
    private static final String UNASSIGNED_DEPARTMENT = "Unassigned";

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeMapper employeeMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final SecureRandom secureRandom = new SecureRandom();

    public EmployeeService(
        EmployeeRepository employeeRepository,
        UserRepository userRepository,
        DepartmentRepository departmentRepository,
        RefreshTokenService refreshTokenService,
        PasswordEncoder passwordEncoder,
        EmployeeMapper employeeMapper,
        ApplicationEventPublisher eventPublisher
    ) {
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.refreshTokenService = refreshTokenService;
        this.passwordEncoder = passwordEncoder;
        this.employeeMapper = employeeMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        String normalizedCode = request.employeeCode().trim().toUpperCase(Locale.ROOT);
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);

        validateUniqueness(null, null, normalizedCode, normalizedEmail);

        Department department = resolveDepartment(request.departmentId(), true);
        Employee manager = resolveReportingManager(null, request.reportingManagerId());
        String photoUrl = normalizePhotoUrl(request.profilePhotoUrl());

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phoneNumber().trim());
        user.setRole(Role.EMPLOYEE);
        user.setDepartment(department != null ? department.getDepartmentName() : UNASSIGNED_DEPARTMENT);
        user.setDesignation(request.designation().trim());
        user.setEmployeeId(normalizedCode);
        user.setProfilePicture(photoUrl);
        user.setStatus(mapAccountStatus(request.employmentStatus()));
        user.setPasswordHash(passwordEncoder.encode(generateInitialSecret()));
        User savedUser = userRepository.save(user);

        Employee employee = new Employee();
        employee.setUser(savedUser);
        EmploymentStatus previousStatus = employee.getEmploymentStatus();
        applyEmployeeAttributes(
            employee,
            normalizedCode,
            request.firstName(),
            request.lastName(),
            request.dateOfBirth(),
            request.gender(),
            normalizedEmail,
            request.phoneNumber(),
            request.alternatePhoneNumber(),
            request.address(),
            photoUrl,
            department,
            request.designation(),
            request.employmentType(),
            request.dateOfJoining(),
            manager,
            request.workLocation(),
            request.employmentStatus(),
            request.emergencyContactName(),
            request.emergencyContactPhone(),
            request.skills()
        );

        Employee saved = employeeRepository.save(employee);
        eventPublisher.publishEvent(new EmployeeCreatedEvent(
            saved.getId(),
            saved.getEmployeeCode(),
            (saved.getFirstName() + " " + saved.getLastName()).trim(),
            saved.getDepartment() != null ? saved.getDepartment().getDepartmentName() : null,
            savedUser.getId(),
            SecurityActorResolver.currentUserId(),
            SecurityActorResolver.currentUserName(),
            saved.getId().toString()
        ));
        return employeeMapper.toResponse(saved, true);
    }

    public PageResponse<EmployeeResponse> listEmployees(
        String search,
        UUID departmentId,
        String designation,
        EmploymentType employmentType,
        EmploymentStatus employmentStatus,
        LocalDate joinedFrom,
        LocalDate joinedTo,
        int page,
        int size,
        String sortBy,
        String sortDir,
        AuthUserPrincipal principal
    ) {
        if (page < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page index must not be negative.");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page size must be between 1 and " + MAX_PAGE_SIZE + ".");
        }
        if (joinedFrom != null && joinedTo != null && joinedFrom.isAfter(joinedTo)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "joinedFrom date must not be after joinedTo date.");
        }

        String resolvedSortBy = (sortBy == null || sortBy.isBlank()) ? "name" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(resolvedSortBy)) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Invalid sort field. Allowed values: name, employeeCode, dateOfJoining, createdAt."
            );
        }

        Sort.Direction direction = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        Sort sort = "name".equals(resolvedSortBy)
            ? Sort.by(direction, "firstName", "lastName")
            : Sort.by(direction, resolvedSortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        String normalizedSearch = normalizeSearchTerm(search);
        String normalizedDesignation = normalizeSearchTerm(designation);

        Specification<Employee> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (employmentType != null) {
                predicates.add(cb.equal(root.get("employmentType"), employmentType));
            }
            if (employmentStatus != null) {
                predicates.add(cb.equal(root.get("employmentStatus"), employmentStatus));
            }
            if (joinedFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dateOfJoining"), joinedFrom));
            }
            if (joinedTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dateOfJoining"), joinedTo));
            }
            if (normalizedDesignation != null) {
                predicates.add(cb.like(cb.lower(root.get("designation")), "%" + normalizedDesignation + "%"));
            }
            if (normalizedSearch != null) {
                String pattern = "%" + normalizedSearch + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("firstName")), pattern),
                    cb.like(cb.lower(root.get("lastName")), pattern),
                    cb.like(
                        cb.lower(cb.concat(cb.concat(root.get("firstName"), " "), root.get("lastName"))),
                        pattern
                    ),
                    cb.like(cb.lower(root.get("employeeCode")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Employee> resultPage = employeeRepository.findAll(spec, pageable);
        User requester = principal.getUser();
        boolean isAdmin = isAdmin(requester);

        Page<EmployeeResponse> mapped = resultPage.map(emp -> {
            boolean includePersonal = isAdmin || emp.getUser().getId().equals(requester.getId());
            return employeeMapper.toResponse(emp, includePersonal);
        });
        return PageResponse.from(mapped);
    }

    public EmployeeResponse getEmployee(UUID id, AuthUserPrincipal principal) {
        Employee employee = findEmployeeOrThrow(id);
        User requester = principal.getUser();
        assertCanReadEmployee(employee, requester);

        boolean includePersonal = isAdmin(requester) || isSelf(employee, requester);
        return employeeMapper.toResponse(employee, includePersonal);
    }

    public EmployeeProfileResponse getEmployeeProfile(UUID id, AuthUserPrincipal principal) {
        Employee employee = findEmployeeOrThrow(id);
        User requester = principal.getUser();
        assertCanReadEmployee(employee, requester);

        boolean self = isSelf(employee, requester);
        boolean includePersonal = isAdmin(requester) || self;
        return employeeMapper.toProfileResponse(employee, includePersonal, self);
    }

    public EmployeeProfileResponse getMyProfile(AuthUserPrincipal principal) {
        Employee employee = employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee profile not found."));
        return employeeMapper.toProfileResponse(employee, true, true);
    }

    @Transactional
    public EmployeeProfileResponse updateMyProfile(UpdateSelfProfileRequest request, AuthUserPrincipal principal) {
        Employee employee = employeeRepository.findWithDetailsByUser_Id(principal.getUser().getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee profile not found."));

        String photoUrl = normalizePhotoUrl(request.profilePhotoUrl());
        employee.setPhoneNumber(request.phoneNumber().trim());
        employee.setAlternatePhoneNumber(normalizeOptional(request.alternatePhoneNumber()));
        employee.setAddress(normalizeOptional(request.address()));
        employee.setProfilePhotoUrl(photoUrl);
        employee.setEmergencyContactName(normalizeOptional(request.emergencyContactName()));
        employee.setEmergencyContactPhone(normalizeOptional(request.emergencyContactPhone()));
        employee.setSkills(normalizeSkills(request.skills()));

        User user = employee.getUser();
        user.setPhone(employee.getPhoneNumber());
        user.setProfilePicture(photoUrl);
        userRepository.save(user);

        Employee saved = employeeRepository.save(employee);
        return employeeMapper.toProfileResponse(saved, true, true);
    }

    @Transactional
    public EmployeeResponse updateEmployee(UUID id, UpdateEmployeeRequest request, AuthUserPrincipal principal) {
        Employee employee = findEmployeeOrThrow(id);
        User user = employee.getUser();

        String normalizedCode = request.employeeCode().trim().toUpperCase(Locale.ROOT);
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        validateUniqueness(employee.getId(), user.getId(), normalizedCode, normalizedEmail);

        UUID existingDeptId = employee.getDepartment() != null ? employee.getDepartment().getId() : null;
        boolean requireActiveDepartment = request.departmentId() != null && !request.departmentId().equals(existingDeptId);
        Department department = resolveDepartment(request.departmentId(), requireActiveDepartment);
        Employee manager = resolveReportingManager(employee.getId(), request.reportingManagerId());
        String photoUrl = normalizePhotoUrl(request.profilePhotoUrl());

        if (isSelf(employee, principal.getUser()) && isDeactivated(request.employmentStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot deactivate or terminate your own account.");
        }
        if (isDeactivated(request.employmentStatus()) && !isDeactivated(employee.getEmploymentStatus())) {
            assertSafeToDeactivate(employee, user);
        }

        // If the employee is leaving their current department and was head of a different department, clear that head ref
        if (existingDeptId != null && (department == null || !existingDeptId.equals(department.getId()))) {
            clearHeadReferenceIfMoved(user.getId(), department);
        }

        EmploymentStatus previousStatus = employee.getEmploymentStatus();
        applyEmployeeAttributes(
            employee,
            normalizedCode,
            request.firstName(),
            request.lastName(),
            request.dateOfBirth(),
            request.gender(),
            normalizedEmail,
            request.phoneNumber(),
            request.alternatePhoneNumber(),
            request.address(),
            photoUrl,
            department,
            request.designation(),
            request.employmentType(),
            request.dateOfJoining(),
            manager,
            request.workLocation(),
            request.employmentStatus(),
            request.emergencyContactName(),
            request.emergencyContactPhone(),
            request.skills()
        );

        user.setFirstName(employee.getFirstName());
        user.setLastName(employee.getLastName());
        user.setEmail(normalizedEmail);
        user.setPhone(employee.getPhoneNumber());
        user.setEmployeeId(normalizedCode);
        user.setDesignation(employee.getDesignation());
        user.setDepartment(department != null ? department.getDepartmentName() : UNASSIGNED_DEPARTMENT);
        user.setProfilePicture(photoUrl);
        user.setStatus(mapAccountStatus(request.employmentStatus()));
        userRepository.save(user);

        if (isDeactivated(request.employmentStatus())) {
            refreshTokenService.revokeAll(user);
        }

        Employee saved = employeeRepository.save(employee);
        if (previousStatus != saved.getEmploymentStatus()) {
            eventPublisher.publishEvent(new EmployeeStatusChangedEvent(
                saved.getId(),
                saved.getEmployeeCode(),
                (saved.getFirstName() + " " + saved.getLastName()).trim(),
                user.getId(),
                previousStatus != null ? previousStatus.name() : "UNKNOWN",
                saved.getEmploymentStatus().name(),
                principal.getUser().getId(),
                SecurityActorResolver.formatName(principal.getUser()),
                saved.getId() + ":" + saved.getEmploymentStatus() + ":" + saved.getUpdatedAt()
            ));
        }
        return employeeMapper.toResponse(saved, true);
    }

    @Transactional
    public EmployeeResponse updateEmployeeStatus(
        UUID id,
        UpdateEmployeeStatusRequest request,
        AuthUserPrincipal principal
    ) {
        Employee employee = findEmployeeOrThrow(id);
        User user = employee.getUser();

        if (isSelf(employee, principal.getUser()) && isDeactivated(request.employmentStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot deactivate or terminate your own account.");
        }

        if (isDeactivated(request.employmentStatus())) {
            assertSafeToDeactivate(employee, user);
            refreshTokenService.revokeAll(user);
        }

        EmploymentStatus previousStatus = employee.getEmploymentStatus();
        employee.setEmploymentStatus(request.employmentStatus());
        user.setStatus(mapAccountStatus(request.employmentStatus()));
        userRepository.save(user);

        Employee saved = employeeRepository.save(employee);
        if (previousStatus != saved.getEmploymentStatus()) {
            eventPublisher.publishEvent(new EmployeeStatusChangedEvent(
                saved.getId(),
                saved.getEmployeeCode(),
                (saved.getFirstName() + " " + saved.getLastName()).trim(),
                user.getId(),
                previousStatus != null ? previousStatus.name() : "UNKNOWN",
                saved.getEmploymentStatus().name(),
                principal.getUser().getId(),
                SecurityActorResolver.formatName(principal.getUser()),
                saved.getId() + ":" + saved.getEmploymentStatus() + ":" + saved.getUpdatedAt()
            ));
        }
        return employeeMapper.toResponse(saved, true);
    }

    @Transactional
    public void deactivateEmployee(UUID id, AuthUserPrincipal principal) {
        Employee employee = findEmployeeOrThrow(id);
        User user = employee.getUser();

        if (isSelf(employee, principal.getUser())) {
            throw new ApiException(HttpStatus.CONFLICT, "You cannot deactivate your own account.");
        }

        assertSafeToDeactivate(employee, user);

        EmploymentStatus previousStatus = employee.getEmploymentStatus();
        employee.setEmploymentStatus(EmploymentStatus.INACTIVE);
        user.setStatus(AccountStatus.SUSPENDED);
        userRepository.save(user);
        Employee saved = employeeRepository.save(employee);
        refreshTokenService.revokeAll(user);
        if (previousStatus != EmploymentStatus.INACTIVE) {
            eventPublisher.publishEvent(new EmployeeStatusChangedEvent(
                saved.getId(),
                saved.getEmployeeCode(),
                (saved.getFirstName() + " " + saved.getLastName()).trim(),
                user.getId(),
                previousStatus != null ? previousStatus.name() : "UNKNOWN",
                EmploymentStatus.INACTIVE.name(),
                principal.getUser().getId(),
                SecurityActorResolver.formatName(principal.getUser()),
                saved.getId() + ":INACTIVE:" + saved.getUpdatedAt()
            ));
        }
    }

    private Employee findEmployeeOrThrow(UUID id) {
        return employeeRepository.findWithDetailsById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found."));
    }

    private void assertCanReadEmployee(Employee employee, User requester) {
        if (requester.getRole() == Role.EMPLOYEE && !isSelf(employee, requester)) {
            throw new AccessDeniedException("Employees can only view their own profile.");
        }
    }

    private void assertSafeToDeactivate(Employee employee, User user) {
        if (departmentRepository.existsByDepartmentHead_Id(user.getId())) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Reassign department head before deactivating or terminating this employee."
            );
        }
        if (employeeRepository.existsByReportingManager_IdAndEmploymentStatus(employee.getId(), EmploymentStatus.ACTIVE)) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Reassign active direct reports before deactivating or terminating this employee."
            );
        }
    }

    private void clearHeadReferenceIfMoved(UUID userId, Department newDepartment) {
        for (Department headed : departmentRepository.findByDepartmentHead_Id(userId)) {
            if (newDepartment == null || !headed.getId().equals(newDepartment.getId())) {
                headed.setDepartmentHead(null);
                departmentRepository.save(headed);
            }
        }
    }

    private void validateUniqueness(UUID employeeId, UUID userId, String code, String email) {
        boolean codeTakenInEmployees = employeeId == null
            ? employeeRepository.existsByEmployeeCodeIgnoreCase(code)
            : employeeRepository.existsByEmployeeCodeIgnoreCaseAndIdNot(code, employeeId);
        boolean codeTakenInUsers = userId == null
            ? userRepository.existsByEmployeeIdIgnoreCase(code)
            : userRepository.existsByEmployeeIdIgnoreCaseAndIdNot(code, userId);

        if (codeTakenInEmployees || codeTakenInUsers) {
            throw new ApiException(HttpStatus.CONFLICT, "An employee with code '" + code + "' already exists.");
        }

        boolean emailTakenInEmployees = employeeId == null
            ? employeeRepository.existsByEmailIgnoreCase(email)
            : employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, employeeId);
        boolean emailTakenInUsers = userId == null
            ? userRepository.existsByEmailIgnoreCase(email)
            : userRepository.existsByEmailIgnoreCaseAndIdNot(email, userId);

        if (emailTakenInEmployees || emailTakenInUsers) {
            throw new ApiException(HttpStatus.CONFLICT, "An employee with email '" + email + "' already exists.");
        }
    }

    private Department resolveDepartment(UUID departmentId, boolean requireActive) {
        if (departmentId == null) {
            return null;
        }
        Department department = departmentRepository.findById(departmentId)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Selected department does not exist."));
        if (requireActive && department.getStatus() != DepartmentStatus.ACTIVE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selected department is inactive.");
        }
        return department;
    }

    private Employee resolveReportingManager(UUID currentEmployeeId, UUID reportingManagerId) {
        if (reportingManagerId == null) {
            return null;
        }
        if (currentEmployeeId != null && currentEmployeeId.equals(reportingManagerId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "An employee cannot report to themselves.");
        }
        Employee manager = employeeRepository.findWithDetailsById(reportingManagerId)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Selected reporting manager does not exist."));
        if (isDeactivated(manager.getEmploymentStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reporting manager must not be inactive or terminated.");
        }
        if (currentEmployeeId != null) {
            Set<UUID> visited = new java.util.HashSet<>();
            Employee cursor = manager.getReportingManager();
            while (cursor != null) {
                if (currentEmployeeId.equals(cursor.getId())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Reporting hierarchy cannot contain a cycle.");
                }
                if (!visited.add(cursor.getId())) {
                    break;
                }
                cursor = cursor.getReportingManager();
            }
        }
        return manager;
    }

    private void applyEmployeeAttributes(
        Employee employee,
        String code,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        Gender gender,
        String email,
        String phoneNumber,
        String alternatePhoneNumber,
        String address,
        String photoUrl,
        Department department,
        String designation,
        EmploymentType employmentType,
        LocalDate dateOfJoining,
        Employee reportingManager,
        String workLocation,
        EmploymentStatus employmentStatus,
        String emergencyContactName,
        String emergencyContactPhone,
        List<String> skills
    ) {
        employee.setEmployeeCode(code);
        employee.setFirstName(firstName.trim());
        employee.setLastName(lastName.trim());
        employee.setDateOfBirth(dateOfBirth);
        employee.setGender(gender);
        employee.setEmail(email);
        employee.setPhoneNumber(phoneNumber.trim());
        employee.setAlternatePhoneNumber(normalizeOptional(alternatePhoneNumber));
        employee.setAddress(normalizeOptional(address));
        employee.setProfilePhotoUrl(photoUrl);
        employee.setDepartment(department);
        employee.setDesignation(designation.trim());
        employee.setEmploymentType(employmentType);
        employee.setDateOfJoining(dateOfJoining);
        employee.setReportingManager(reportingManager);
        employee.setWorkLocation(normalizeOptional(workLocation));
        employee.setEmploymentStatus(employmentStatus);
        employee.setEmergencyContactName(normalizeOptional(emergencyContactName));
        employee.setEmergencyContactPhone(normalizeOptional(emergencyContactPhone));
        employee.setSkills(normalizeSkills(skills));
    }

    private List<String> normalizeSkills(List<String> rawSkills) {
        if (rawSkills == null || rawSkills.isEmpty()) {
            return List.of();
        }
        Set<String> unique = new LinkedHashSet<>();
        for (String skill : rawSkills) {
            if (skill != null && !skill.isBlank()) {
                unique.add(skill.trim());
            }
        }
        return new ArrayList<>(unique);
    }

    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String normalizeSearchTerm(String value) {
        return (value == null || value.isBlank()) ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhotoUrl(String url) {
        String normalized = normalizeOptional(url);
        if (normalized == null) {
            return null;
        }
        String lower = normalized.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("https://") && !lower.startsWith("http://") && !lower.startsWith("/")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Profile photo URL must start with http://, https://, or /.");
        }
        return normalized;
    }

    private AccountStatus mapAccountStatus(EmploymentStatus status) {
        return isDeactivated(status) ? AccountStatus.SUSPENDED : AccountStatus.ACTIVE;
    }

    private boolean isDeactivated(EmploymentStatus status) {
        return status == EmploymentStatus.INACTIVE || status == EmploymentStatus.TERMINATED;
    }

    private boolean isAdmin(User user) {
        return user.getRole() == Role.SUPER_ADMIN || user.getRole() == Role.HR_ADMIN;
    }

    private boolean isSelf(Employee employee, User requester) {
        return employee.getUser().getId().equals(requester.getId());
    }

    private String generateInitialSecret() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
