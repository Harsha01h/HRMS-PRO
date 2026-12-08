package com.hrmspro.modules.employee;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hrmspro.modules.auth.repository.PasswordResetTokenRepository;
import com.hrmspro.modules.auth.repository.RefreshTokenRepository;
import com.hrmspro.modules.auth.service.RefreshTokenService;
import com.hrmspro.modules.auth.service.TokenHashService;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.employee.controller.EmployeeController;
import com.hrmspro.modules.employee.domain.Employee;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.domain.Gender;
import com.hrmspro.modules.employee.mapper.EmployeeMapper;
import com.hrmspro.modules.employee.repository.EmployeeRepository;
import com.hrmspro.modules.employee.service.EmployeeService;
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
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = {EmployeeController.class})
@ActiveProfiles("test")
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    EmployeeService.class,
    EmployeeMapper.class,
    RefreshTokenService.class,
    TokenHashService.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class EmployeeModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private EmployeeRepository employeeRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private DepartmentRepository departmentRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, User> usersById = new ConcurrentHashMap<>();
    private final Map<UUID, Employee> employeesById = new ConcurrentHashMap<>();
    private final Map<UUID, Department> departmentsById = new ConcurrentHashMap<>();

    private User superAdminUser;
    private User hrAdminUser;
    private User managerUser;
    private User employeeUser;

    private Employee superAdminEmp;
    private Employee hrAdminEmp;
    private Employee managerEmp;
    private Employee employeeEmp;

    private Department engDept;
    private Department finDept;
    private Department inactiveDept;

    @BeforeEach
    void setUp() {
        usersById.clear();
        employeesById.clear();
        departmentsById.clear();

        engDept = createDepartment("Engineering", "ENG", DepartmentStatus.ACTIVE);
        finDept = createDepartment("Finance", "FIN", DepartmentStatus.ACTIVE);
        inactiveDept = createDepartment("Legacy", "LEG", DepartmentStatus.INACTIVE);

        superAdminUser = createUser("Riya", "Shah", "superadmin@test.local", Role.SUPER_ADMIN, "Engineering", "EMP-0001", AccountStatus.ACTIVE);
        hrAdminUser = createUser("Kabir", "Mehta", "hradmin@test.local", Role.HR_ADMIN, "Engineering", "EMP-0002", AccountStatus.ACTIVE);
        managerUser = createUser("Ananya", "Rao", "manager@test.local", Role.SENIOR_MANAGER, "Engineering", "EMP-0003", AccountStatus.ACTIVE);
        employeeUser = createUser("Dev", "Khanna", "employee@test.local", Role.EMPLOYEE, "Finance", "EMP-0004", AccountStatus.ACTIVE);

        engDept.setDepartmentHead(managerUser);

        superAdminEmp = createEmployee(superAdminUser, engDept, null, "Platform Admin", EmploymentType.FULL_TIME, EmploymentStatus.ACTIVE, LocalDate.of(2024, 1, 10));
        hrAdminEmp = createEmployee(hrAdminUser, engDept, superAdminEmp, "HR Admin", EmploymentType.FULL_TIME, EmploymentStatus.ACTIVE, LocalDate.of(2024, 3, 15));
        managerEmp = createEmployee(managerUser, engDept, superAdminEmp, "Engineering Manager", EmploymentType.FULL_TIME, EmploymentStatus.ACTIVE, LocalDate.of(2024, 5, 1));
        employeeEmp = createEmployee(employeeUser, finDept, managerEmp, "Payroll Analyst", EmploymentType.CONTRACT, EmploymentStatus.ON_LEAVE, LocalDate.of(2025, 2, 20));

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        });
        when(userRepository.existsByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream().anyMatch(u -> u.getEmail().equalsIgnoreCase(email));
        });
        when(userRepository.existsByEmailIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return usersById.values().stream().anyMatch(u -> !u.getId().equals(id) && u.getEmail().equalsIgnoreCase(email));
        });
        when(userRepository.existsByEmployeeIdIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0, String.class);
            return usersById.values().stream().anyMatch(u -> u.getEmployeeId().equalsIgnoreCase(code));
        });
        when(userRepository.existsByEmployeeIdIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String code = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return usersById.values().stream().anyMatch(u -> !u.getId().equals(id) && u.getEmployeeId().equalsIgnoreCase(code));
        });
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0, User.class);
            if (u.getId() == null) {
                u.setId(UUID.randomUUID());
            }
            if (u.getCreatedDate() == null) {
                u.setCreatedDate(OffsetDateTime.now());
            }
            u.setUpdatedDate(OffsetDateTime.now());
            usersById.put(u.getId(), u);
            return u;
        });

        when(departmentRepository.findById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(departmentsById.get(inv.getArgument(0, UUID.class)))
        );
        when(departmentRepository.existsByDepartmentHead_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID headUserId = inv.getArgument(0, UUID.class);
            return departmentsById.values().stream()
                .anyMatch(d -> d.getDepartmentHead() != null && d.getDepartmentHead().getId().equals(headUserId));
        });
        when(departmentRepository.findByDepartmentHead_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID headUserId = inv.getArgument(0, UUID.class);
            return departmentsById.values().stream()
                .filter(d -> d.getDepartmentHead() != null && d.getDepartmentHead().getId().equals(headUserId))
                .toList();
        });

        when(employeeRepository.existsByEmployeeCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0, String.class);
            return employeesById.values().stream().anyMatch(e -> e.getEmployeeCode().equalsIgnoreCase(code));
        });
        when(employeeRepository.existsByEmployeeCodeIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String code = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return employeesById.values().stream().anyMatch(e -> !e.getId().equals(id) && e.getEmployeeCode().equalsIgnoreCase(code));
        });
        when(employeeRepository.existsByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return employeesById.values().stream().anyMatch(e -> e.getEmail().equalsIgnoreCase(email));
        });
        when(employeeRepository.existsByEmailIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return employeesById.values().stream().anyMatch(e -> !e.getId().equals(id) && e.getEmail().equalsIgnoreCase(email));
        });
        when(employeeRepository.findWithDetailsById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(employeesById.get(inv.getArgument(0, UUID.class)))
        );
        when(employeeRepository.findWithDetailsByUser_Id(any(UUID.class))).thenAnswer(inv -> {
            UUID uid = inv.getArgument(0, UUID.class);
            return employeesById.values().stream().filter(e -> e.getUser().getId().equals(uid)).findFirst();
        });
        when(employeeRepository.existsByReportingManager_IdAndEmploymentStatus(any(UUID.class), any(EmploymentStatus.class))).thenAnswer(inv -> {
            UUID mgrId = inv.getArgument(0, UUID.class);
            EmploymentStatus status = inv.getArgument(1, EmploymentStatus.class);
            return employeesById.values().stream().anyMatch(e ->
                e.getReportingManager() != null
                    && e.getReportingManager().getId().equals(mgrId)
                    && e.getEmploymentStatus() == status
            );
        });
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
            Employee emp = inv.getArgument(0, Employee.class);
            OffsetDateTime now = OffsetDateTime.now();
            if (emp.getId() == null) {
                emp.setId(UUID.randomUUID());
            }
            if (emp.getCreatedAt() == null) {
                emp.setCreatedAt(now);
            }
            emp.setUpdatedAt(now);
            employeesById.put(emp.getId(), emp);
            return emp;
        });

        when(employeeRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pageable = inv.getArgument(1, Pageable.class);
            List<Employee> all = new ArrayList<>(employeesById.values());
            Sort.Order order = pageable.getSort().stream().findFirst().orElse(Sort.Order.asc("firstName"));
            Comparator<Employee> cmp = switch (order.getProperty()) {
                case "employeeCode" -> Comparator.comparing(Employee::getEmployeeCode, String.CASE_INSENSITIVE_ORDER);
                case "dateOfJoining" -> Comparator.comparing(Employee::getDateOfJoining);
                default -> Comparator.comparing(Employee::getFirstName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(Employee::getLastName, String.CASE_INSENSITIVE_ORDER);
            };
            if (order.isDescending()) {
                cmp = cmp.reversed();
            }
            all.sort(cmp);
            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), all.size());
            List<Employee> slice = start >= all.size() ? List.of() : all.subList(start, end);
            return new PageImpl<>(slice, pageable, all.size());
        });
    }

    private Department createDepartment(String name, String code, DepartmentStatus status) {
        Department d = new Department();
        d.setId(UUID.randomUUID());
        d.setDepartmentName(name);
        d.setDepartmentCode(code);
        d.setStatus(status);
        d.setCreatedAt(OffsetDateTime.now());
        d.setUpdatedAt(OffsetDateTime.now());
        departmentsById.put(d.getId(), d);
        return d;
    }

    private User createUser(
        String firstName,
        String lastName,
        String email,
        Role role,
        String deptName,
        String employeeId,
        AccountStatus status
    ) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setEmail(email);
        u.setPhone("+91 90000 11111");
        u.setRole(role);
        u.setDepartment(deptName);
        u.setDesignation("Staff");
        u.setEmployeeId(employeeId);
        u.setStatus(status);
        u.setPasswordHash("hashed");
        u.setCreatedDate(OffsetDateTime.now());
        u.setUpdatedDate(OffsetDateTime.now());
        usersById.put(u.getId(), u);
        return u;
    }

    private Employee createEmployee(
        User user,
        Department department,
        Employee manager,
        String designation,
        EmploymentType type,
        EmploymentStatus status,
        LocalDate joiningDate
    ) {
        Employee e = new Employee();
        e.setId(UUID.randomUUID());
        e.setUser(user);
        e.setEmployeeCode(user.getEmployeeId());
        e.setFirstName(user.getFirstName());
        e.setLastName(user.getLastName());
        e.setEmail(user.getEmail());
        e.setPhoneNumber(user.getPhone());
        e.setAddress("123 MG Road");
        e.setDepartment(department);
        e.setDesignation(designation);
        e.setEmploymentType(type);
        e.setDateOfJoining(joiningDate);
        e.setReportingManager(manager);
        e.setWorkLocation("Bengaluru");
        e.setEmploymentStatus(status);
        e.setGender(Gender.PREFER_NOT_TO_SAY);
        e.setEmergencyContactName("Emergency Contact");
        e.setEmergencyContactPhone("+91 99999 00000");
        e.setSkills(List.of("Java", "Spring"));
        e.setCreatedAt(OffsetDateTime.now());
        e.setUpdatedAt(OffsetDateTime.now());
        employeesById.put(e.getId(), e);
        return e;
    }

    private String bearer(User u) {
        return "Bearer " + jwtService.generateAccessToken(u);
    }

    private Map<String, Object> validCreatePayload(String code, String email, UUID deptId, UUID managerId) {
        Map<String, Object> body = new HashMap<>();
        body.put("employeeCode", code);
        body.put("firstName", "Priya");
        body.put("lastName", "Nair");
        body.put("dateOfBirth", "1996-06-15");
        body.put("gender", "FEMALE");
        body.put("email", email);
        body.put("phoneNumber", "+91 98111 22222");
        body.put("address", "Indiranagar, Bengaluru");
        body.put("departmentId", deptId);
        body.put("designation", "Software Engineer");
        body.put("employmentType", "FULL_TIME");
        body.put("dateOfJoining", "2026-01-10");
        body.put("reportingManagerId", managerId);
        body.put("workLocation", "Bengaluru");
        body.put("employmentStatus", "ACTIVE");
        body.put("emergencyContactName", "Suresh Nair");
        body.put("emergencyContactPhone", "+91 98111 33333");
        body.put("skills", List.of("React", "TypeScript"));
        return body;
    }

    @Test
    void createEmployeeValidationDuplicatesAndReferences() throws Exception {
        // 1. Successful creation
        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(hrAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreatePayload("emp-0009", "priya.nair@test.local", engDept.getId(), managerEmp.getId()))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.employeeCode").value("EMP-0009"))
            .andExpect(jsonPath("$.role").value("EMPLOYEE"))
            .andExpect(jsonPath("$.department.departmentCode").value("ENG"))
            .andExpect(jsonPath("$.reportingManager.employeeCode").value("EMP-0003"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());

        // 2. Duplicate employee code
        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(superAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreatePayload("emp-0001", "unique@test.local", engDept.getId(), null))))
            .andExpect(status().isConflict());

        // 3. Duplicate email
        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(superAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreatePayload("EMP-0099", "employee@test.local", engDept.getId(), null))))
            .andExpect(status().isConflict());

        // 4. Required-field validation
        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(superAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("employeeCode", "", "email", "bad"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.employeeCode").isNotEmpty())
            .andExpect(jsonPath("$.fieldErrors.email").isNotEmpty())
            .andExpect(jsonPath("$.fieldErrors.firstName").isNotEmpty());

        // 5. Invalid/inactive department
        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(superAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreatePayload("EMP-0100", "u1@test.local", UUID.randomUUID(), null))))
            .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(superAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreatePayload("EMP-0101", "u2@test.local", inactiveDept.getId(), null))))
            .andExpect(status().isBadRequest());

        // 6. Invalid reporting manager
        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(superAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreatePayload("EMP-0102", "u3@test.local", engDept.getId(), UUID.randomUUID()))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void listingSearchFilteringPaginationAndSortingWork() throws Exception {
        // Pagination
        mockMvc.perform(get("/api/v1/employees")
                .header("Authorization", bearer(superAdminUser))
                .param("page", "0")
                .param("size", "2")
                .param("sortBy", "employeeCode")
                .param("sortDir", "asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(2)))
            .andExpect(jsonPath("$.totalElements").value(4))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.items[0].employeeCode").value("EMP-0001"));

        // Exercise Specification filtering (search, departmentId, status, type, dateOfJoining)
        when(employeeRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Specification<Employee> spec = inv.getArgument(0, Specification.class);
            Pageable pageable = inv.getArgument(1, Pageable.class);

            CriteriaBuilder cb = org.mockito.Mockito.mock(CriteriaBuilder.class);
            @SuppressWarnings("unchecked")
            Root<Employee> root = org.mockito.Mockito.mock(Root.class);
            @SuppressWarnings("unchecked")
            Path<Object> path = org.mockito.Mockito.mock(Path.class);
            when(root.get(anyString())).thenReturn(path);
            when(path.get(anyString())).thenReturn(path);
            when(cb.lower(any())).thenReturn(org.mockito.Mockito.mock(Expression.class));
            when(cb.concat(any(Expression.class), anyString())).thenReturn(org.mockito.Mockito.mock(Expression.class));
            when(cb.concat(any(Expression.class), any(Expression.class))).thenReturn(org.mockito.Mockito.mock(Expression.class));
            when(cb.like(any(), anyString())).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.equal(any(), any())).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.greaterThanOrEqualTo(any(), any(LocalDate.class))).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.lessThanOrEqualTo(any(), any(LocalDate.class))).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.or(any(Predicate[].class))).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.and(any(Predicate[].class))).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            spec.toPredicate(root, null, cb);

            List<Employee> filtered = employeesById.values().stream()
                .filter(e -> e.getDepartment().getId().equals(finDept.getId()) && e.getEmploymentStatus() == EmploymentStatus.ON_LEAVE)
                .toList();
            return new PageImpl<>(filtered, pageable, filtered.size());
        });

        mockMvc.perform(get("/api/v1/employees")
                .header("Authorization", bearer(managerUser))
                .param("search", "Dev")
                .param("departmentId", finDept.getId().toString())
                .param("employmentStatus", "ON_LEAVE")
                .param("employmentType", "CONTRACT")
                .param("joinedFrom", "2025-01-01")
                .param("joinedTo", "2025-12-31"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andExpect(jsonPath("$.items[0].employeeCode").value("EMP-0004"))
            // SENIOR_MANAGER sees masked sensitive personal fields on other employees
            .andExpect(jsonPath("$.items[0].address").isEmpty())
            .andExpect(jsonPath("$.items[0].emergencyContactPhone").isEmpty());
    }

    @Test
    void detailUpdateSelfReportingPreventionAndInvalidIdHandlingWork() throws Exception {
        // Invalid UUID -> 400; Not found -> 404
        mockMvc.perform(get("/api/v1/employees/not-a-uuid").header("Authorization", bearer(superAdminUser)))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/employees/" + UUID.randomUUID()).header("Authorization", bearer(superAdminUser)))
            .andExpect(status().isNotFound());

        // Self-reporting prevention
        Map<String, Object> selfReport = validCreatePayload("EMP-0004", "employee@test.local", finDept.getId(), employeeEmp.getId());
        mockMvc.perform(put("/api/v1/employees/" + employeeEmp.getId())
                .header("Authorization", bearer(hrAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(selfReport)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("An employee cannot report to themselves."));

        // Valid update syncs User fields & department
        Map<String, Object> updateBody = validCreatePayload("EMP-0004", "dev.updated@test.local", engDept.getId(), managerEmp.getId());
        updateBody.put("firstName", "Dev");
        updateBody.put("lastName", "Khanna");
        updateBody.put("designation", "Senior Analyst");
        updateBody.put("employmentStatus", "ACTIVE");

        mockMvc.perform(put("/api/v1/employees/" + employeeEmp.getId())
                .header("Authorization", bearer(hrAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value("dev.updated@test.local"))
            .andExpect(jsonPath("$.department.departmentCode").value("ENG"))
            .andExpect(jsonPath("$.designation").value("Senior Analyst"))
            .andExpect(jsonPath("$.employmentStatus").value("ACTIVE"));

        assertThat(employeeUser.getDepartment()).isEqualTo("Engineering");
        assertThat(employeeUser.getEmail()).isEqualTo("dev.updated@test.local");
    }

    @Test
    void statusChangeAndSafeDeactivationRespectReferences() throws Exception {
        // Cannot deactivate manager while they are departmentHead
        mockMvc.perform(patch("/api/v1/employees/" + managerEmp.getId() + "/status")
                .header("Authorization", bearer(superAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("employmentStatus", "INACTIVE"))))
            .andExpect(status().isConflict());

        // Cannot delete/deactivate self
        mockMvc.perform(delete("/api/v1/employees/" + superAdminEmp.getId())
                .header("Authorization", bearer(superAdminUser)))
            .andExpect(status().isConflict());

        // Safe deactivation of leaf employee sets INACTIVE + SUSPENDED without deleting records
        mockMvc.perform(delete("/api/v1/employees/" + employeeEmp.getId())
                .header("Authorization", bearer(hrAdminUser)))
            .andExpect(status().isNoContent());

        assertThat(employeeEmp.getEmploymentStatus()).isEqualTo(EmploymentStatus.INACTIVE);
        assertThat(employeeUser.getStatus()).isEqualTo(AccountStatus.SUSPENDED);
        assertThat(employeesById).containsKey(employeeEmp.getId());

        // Reactivate via status endpoint
        mockMvc.perform(patch("/api/v1/employees/" + employeeEmp.getId() + "/status")
                .header("Authorization", bearer(hrAdminUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("employmentStatus", "ACTIVE"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.employmentStatus").value("ACTIVE"));
        assertThat(employeeUser.getStatus()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void rbacAndSelfProfileRulesEnforcedAcrossAllRoles() throws Exception {
        // Unauthenticated -> 401
        mockMvc.perform(get("/api/v1/employees")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/employees/me/profile")).andExpect(status().isUnauthorized());

        // EMPLOYEE cannot list all employees or access another employee's details/profile -> 403
        mockMvc.perform(get("/api/v1/employees").header("Authorization", bearer(employeeUser)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/employees/" + managerEmp.getId()).header("Authorization", bearer(employeeUser)))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/employees/" + managerEmp.getId() + "/profile").header("Authorization", bearer(employeeUser)))
            .andExpect(status().isForbidden());

        // EMPLOYEE can access and update own permitted profile fields
        mockMvc.perform(get("/api/v1/employees/" + employeeEmp.getId()).header("Authorization", bearer(employeeUser)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.address").value("123 MG Road"));

        mockMvc.perform(get("/api/v1/employees/me/profile").header("Authorization", bearer(employeeUser)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.canEditPersonalDetails").value(true));

        mockMvc.perform(put("/api/v1/employees/me/profile")
                .header("Authorization", bearer(employeeUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "phoneNumber", "+91 95555 44444",
                    "alternatePhoneNumber", "+91 95555 00000",
                    "address", "HSR Layout, Bengaluru",
                    "emergencyContactName", "Rohan Khanna",
                    "emergencyContactPhone", "+91 95555 11111",
                    "skills", List.of("Excel", "Payroll")
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.phoneNumber").value("+91 95555 44444"))
            .andExpect(jsonPath("$.address").value("HSR Layout, Bengaluru"))
            .andExpect(jsonPath("$.employeeCode").value("EMP-0004"));

        // SENIOR_MANAGER can read employees, but gets 403 on write operations
        mockMvc.perform(get("/api/v1/employees/" + employeeEmp.getId() + "/profile").header("Authorization", bearer(managerUser)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.canEditPersonalDetails").value(false))
            .andExpect(jsonPath("$.address").isEmpty());

        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(managerUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/employees")
                .header("Authorization", bearer(managerUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validCreatePayload("EMP-0777", "m@test.local", engDept.getId(), null))))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/employees/" + employeeEmp.getId() + "/status")
                .header("Authorization", bearer(managerUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("employmentStatus", "ON_LEAVE"))))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/employees/" + employeeEmp.getId())
                .header("Authorization", bearer(managerUser)))
            .andExpect(status().isForbidden());
    }
}
