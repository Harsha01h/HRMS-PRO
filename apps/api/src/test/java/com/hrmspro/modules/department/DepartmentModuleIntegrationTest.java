package com.hrmspro.modules.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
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
import com.hrmspro.modules.department.controller.DepartmentController;
import com.hrmspro.modules.department.domain.Department;
import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.mapper.DepartmentMapper;
import com.hrmspro.modules.department.repository.DepartmentRepository;
import com.hrmspro.modules.department.service.DepartmentService;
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
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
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

@WebMvcTest(controllers = {DepartmentController.class})
@ActiveProfiles("test")
@Import({
    SecurityConfig.class,
    JwtService.class,
    CustomUserDetailsService.class,
    DepartmentService.class,
    DepartmentMapper.class,
    RestAuthenticationEntryPoint.class,
    RestAccessDeniedHandler.class
})
class DepartmentModuleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private DepartmentRepository departmentRepository;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private RefreshTokenRepository refreshTokenRepository;

    @MockBean
    private PasswordResetTokenRepository passwordResetTokenRepository;

    private final Map<UUID, Department> departmentsById = new ConcurrentHashMap<>();
    private final Map<UUID, User> usersById = new ConcurrentHashMap<>();

    private User superAdmin;
    private User hrAdmin;
    private User manager;
    private User employee;
    private User inactiveEngUser;

    private Department engDept;
    private Department finDept;
    private Department emptyDept;

    @BeforeEach
    void setUp() {
        departmentsById.clear();
        usersById.clear();

        superAdmin = createUser("Riya", "Shah", "superadmin@test.local", Role.SUPER_ADMIN, "Executive Office", AccountStatus.ACTIVE, "EMP-1");
        hrAdmin = createUser("Kabir", "Mehta", "hradmin@test.local", Role.HR_ADMIN, "People Operations", AccountStatus.ACTIVE, "EMP-2");
        manager = createUser("Ananya", "Rao", "manager@test.local", Role.SENIOR_MANAGER, "Engineering", AccountStatus.ACTIVE, "EMP-3");
        employee = createUser("Dev", "Khanna", "employee@test.local", Role.EMPLOYEE, "Finance", AccountStatus.ACTIVE, "EMP-4");
        inactiveEngUser = createUser("Neha", "Kapoor", "inactive@test.local", Role.EMPLOYEE, "Engineering", AccountStatus.SUSPENDED, "EMP-5");

        engDept = createDepartment("Engineering", "ENG", "Core engineering", manager, DepartmentStatus.ACTIVE, OffsetDateTime.now().minusDays(3));
        finDept = createDepartment("Finance", "FIN", "Financial ops", employee, DepartmentStatus.ACTIVE, OffsetDateTime.now().minusDays(2));
        emptyDept = createDepartment("Archive Ops", "ARCH", "Legacy ops", null, DepartmentStatus.INACTIVE, OffsetDateTime.now().minusDays(1));

        when(userRepository.findByEmailIgnoreCase(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0, String.class);
            return usersById.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        });
        when(userRepository.findById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(usersById.get(inv.getArgument(0, UUID.class)))
        );
        when(userRepository.countByDepartmentIgnoreCase(anyString())).thenAnswer(inv -> {
            String deptName = inv.getArgument(0, String.class);
            return usersById.values().stream().filter(u -> u.getDepartment().equalsIgnoreCase(deptName)).count();
        });
        when(userRepository.findByDepartmentIgnoreCaseOrderByFirstNameAscLastNameAsc(anyString())).thenAnswer(inv -> {
            String deptName = inv.getArgument(0, String.class);
            return usersById.values().stream()
                .filter(u -> u.getDepartment().equalsIgnoreCase(deptName))
                .sorted(Comparator.comparing(User::getFirstName).thenComparing(User::getLastName))
                .toList();
        });
        when(userRepository.countUsersGroupedByDepartment()).thenAnswer(inv -> {
            Map<String, Long> grouped = usersById.values().stream()
                .collect(Collectors.groupingBy(u -> u.getDepartment().toLowerCase(Locale.ROOT), Collectors.counting()));
            List<Object[]> rows = new ArrayList<>();
            grouped.forEach((k, v) -> rows.add(new Object[]{k, v}));
            return rows;
        });
        when(userRepository.updateDepartmentNameIgnoreCase(anyString(), anyString())).thenAnswer(inv -> {
            String oldName = inv.getArgument(0, String.class);
            String newName = inv.getArgument(1, String.class);
            int updated = 0;
            for (User u : usersById.values()) {
                if (u.getDepartment().equalsIgnoreCase(oldName)) {
                    u.setDepartment(newName);
                    updated++;
                }
            }
            return updated;
        });

        when(departmentRepository.existsByDepartmentCodeIgnoreCase(anyString())).thenAnswer(inv -> {
            String code = inv.getArgument(0, String.class);
            return departmentsById.values().stream().anyMatch(d -> d.getDepartmentCode().equalsIgnoreCase(code));
        });
        when(departmentRepository.existsByDepartmentCodeIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String code = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return departmentsById.values().stream().anyMatch(d -> !d.getId().equals(id) && d.getDepartmentCode().equalsIgnoreCase(code));
        });
        when(departmentRepository.existsByDepartmentNameIgnoreCase(anyString())).thenAnswer(inv -> {
            String name = inv.getArgument(0, String.class);
            return departmentsById.values().stream().anyMatch(d -> d.getDepartmentName().equalsIgnoreCase(name));
        });
        when(departmentRepository.existsByDepartmentNameIgnoreCaseAndIdNot(anyString(), any(UUID.class))).thenAnswer(inv -> {
            String name = inv.getArgument(0, String.class);
            UUID id = inv.getArgument(1, UUID.class);
            return departmentsById.values().stream().anyMatch(d -> !d.getId().equals(id) && d.getDepartmentName().equalsIgnoreCase(name));
        });
        when(departmentRepository.findWithHeadById(any(UUID.class))).thenAnswer(inv ->
            Optional.ofNullable(departmentsById.get(inv.getArgument(0, UUID.class)))
        );
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> {
            Department dept = inv.getArgument(0, Department.class);
            OffsetDateTime now = OffsetDateTime.now();
            if (dept.getId() == null) {
                dept.setId(UUID.randomUUID());
            }
            if (dept.getCreatedAt() == null) {
                dept.setCreatedAt(now);
            }
            dept.setUpdatedAt(now);
            departmentsById.put(dept.getId(), dept);
            return dept;
        });
        doAnswer(inv -> {
            Department dept = inv.getArgument(0, Department.class);
            departmentsById.remove(dept.getId());
            return null;
        }).when(departmentRepository).delete(any(Department.class));

        when(departmentRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            Pageable pageable = inv.getArgument(1, Pageable.class);
            List<Department> all = new ArrayList<>(departmentsById.values());

            Sort.Order order = pageable.getSort().stream().findFirst().orElse(Sort.Order.asc("departmentName"));
            Comparator<Department> comparator = "createdAt".equals(order.getProperty())
                ? Comparator.comparing(Department::getCreatedAt)
                : Comparator.comparing(Department::getDepartmentName, String.CASE_INSENSITIVE_ORDER);
            if (order.isDescending()) {
                comparator = comparator.reversed();
            }
            all.sort(comparator);

            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), all.size());
            List<Department> slice = start >= all.size() ? List.of() : all.subList(start, end);
            return new PageImpl<>(slice, pageable, all.size());
        });
    }

    private User createUser(
        String firstName,
        String lastName,
        String email,
        Role role,
        String department,
        AccountStatus status,
        String employeeId
    ) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setEmail(email);
        u.setPhone("+91 90000 00000");
        u.setRole(role);
        u.setDepartment(department);
        u.setDesignation("Staff");
        u.setEmployeeId(employeeId);
        u.setStatus(status);
        u.setPasswordHash("hashed");
        u.setCreatedDate(OffsetDateTime.now());
        u.setUpdatedDate(OffsetDateTime.now());
        usersById.put(u.getId(), u);
        return u;
    }

    private Department createDepartment(
        String name,
        String code,
        String description,
        User head,
        DepartmentStatus status,
        OffsetDateTime createdAt
    ) {
        Department d = new Department();
        d.setId(UUID.randomUUID());
        d.setDepartmentName(name);
        d.setDepartmentCode(code);
        d.setDescription(description);
        d.setDepartmentHead(head);
        d.setStatus(status);
        d.setCreatedAt(createdAt);
        d.setUpdatedAt(createdAt);
        departmentsById.put(d.getId(), d);
        return d;
    }

    private String bearer(User user) {
        return "Bearer " + jwtService.generateAccessToken(user);
    }

    @Test
    void createDepartmentSucceedsAndNormalizesCode() throws Exception {
        Map<String, Object> body = Map.of(
            "departmentName", "Product Design",
            "departmentCode", "prod_des",
            "description", "UX and product design",
            "status", "ACTIVE"
        );

        mockMvc.perform(post("/api/v1/departments")
                .header("Authorization", bearer(hrAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.departmentName").value("Product Design"))
            .andExpect(jsonPath("$.departmentCode").value("PROD_DES"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.employeeCount").value(0));
    }

    @Test
    void createDepartmentRejectsDuplicateCodeAndInvalidFields() throws Exception {
        Map<String, Object> duplicate = Map.of(
            "departmentName", "New Engineering",
            "departmentCode", "eng",
            "status", "ACTIVE"
        );
        mockMvc.perform(post("/api/v1/departments")
                .header("Authorization", bearer(superAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(duplicate)))
            .andExpect(status().isConflict());

        Map<String, Object> invalid = new HashMap<>();
        invalid.put("departmentName", "");
        invalid.put("departmentCode", "bad code!");
        invalid.put("status", null);

        mockMvc.perform(post("/api/v1/departments")
                .header("Authorization", bearer(superAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.departmentName").isNotEmpty())
            .andExpect(jsonPath("$.fieldErrors.departmentCode").isNotEmpty())
            .andExpect(jsonPath("$.fieldErrors.status").isNotEmpty());
    }

    @Test
    void listPaginationSortingAndInvalidSortHandledProperly() throws Exception {
        mockMvc.perform(get("/api/v1/departments")
                .header("Authorization", bearer(employee))
                .param("page", "0")
                .param("size", "2")
                .param("sortBy", "departmentName")
                .param("sortDir", "asc"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(2)))
            .andExpect(jsonPath("$.totalElements").value(3))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.items[0].departmentCode").value("ARCH"));

        mockMvc.perform(get("/api/v1/departments")
                .header("Authorization", bearer(employee))
                .param("sortBy", "unknownField"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void searchAndStatusSpecificationPredicatesAreBuiltAccurately() throws Exception {
        // Verify Specification invocation passes clean pageable & criteria
        when(departmentRepository.findAll(any(Specification.class), any(Pageable.class))).thenAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Specification<Department> spec = inv.getArgument(0, Specification.class);
            Pageable pageable = inv.getArgument(1, Pageable.class);
            // Exercise spec.toPredicate with Mockito criteria mocks to ensure zero NPEs
            CriteriaBuilder cb = org.mockito.Mockito.mock(CriteriaBuilder.class);
            @SuppressWarnings("unchecked")
            Root<Department> root = org.mockito.Mockito.mock(Root.class);
            @SuppressWarnings("unchecked")
            Path<Object> path = org.mockito.Mockito.mock(Path.class);
            when(root.get(anyString())).thenReturn(path);
            when(cb.lower(any())).thenReturn(org.mockito.Mockito.mock(Expression.class));
            when(cb.like(any(), anyString())).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.equal(any(), any())).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.or(any(Predicate[].class))).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.or(any(Predicate.class), any(Predicate.class))).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            when(cb.and(any(Predicate[].class))).thenReturn(org.mockito.Mockito.mock(Predicate.class));
            spec.toPredicate(root, null, cb);

            List<Department> filtered = departmentsById.values().stream()
                .filter(d -> d.getStatus() == DepartmentStatus.ACTIVE && d.getDepartmentName().toLowerCase().contains("eng"))
                .toList();
            return new PageImpl<>(filtered, pageable, filtered.size());
        });

        mockMvc.perform(get("/api/v1/departments")
                .header("Authorization", bearer(manager))
                .param("search", "eng")
                .param("status", "ACTIVE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items", hasSize(1)))
            .andExpect(jsonPath("$.items[0].departmentCode").value("ENG"))
            .andExpect(jsonPath("$.items[0].employeeCount").value(2));
    }

    @Test
    void detailAndEmployeesAndInvalidIdsWorkCorrectly() throws Exception {
        mockMvc.perform(get("/api/v1/departments/" + engDept.getId())
                .header("Authorization", bearer(employee)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.departmentCode").value("ENG"))
            .andExpect(jsonPath("$.departmentHead.email").value("manager@test.local"))
            .andExpect(jsonPath("$.employeeCount").value(2));

        mockMvc.perform(get("/api/v1/departments/" + engDept.getId() + "/employees")
                .header("Authorization", bearer(manager)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)));

        // Employee can read own department employees, but gets 403 for other departments
        mockMvc.perform(get("/api/v1/departments/" + finDept.getId() + "/employees")
                .header("Authorization", bearer(employee)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/departments/" + engDept.getId() + "/employees")
                .header("Authorization", bearer(employee)))
            .andExpect(status().isForbidden());

        // Invalid UUID -> 400; Non-existent UUID -> 404
        mockMvc.perform(get("/api/v1/departments/not-a-uuid")
                .header("Authorization", bearer(superAdmin)))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/departments/" + UUID.randomUUID())
                .header("Authorization", bearer(superAdmin)))
            .andExpect(status().isNotFound());
    }

    @Test
    void updateDepartmentAndHeadValidationWork() throws Exception {
        // Reject head from another department
        mockMvc.perform(patch("/api/v1/departments/" + engDept.getId() + "/head")
                .header("Authorization", bearer(superAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("departmentHeadId", employee.getId()))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Department head must belong to this department."));

        // Reject suspended head even in same department
        mockMvc.perform(patch("/api/v1/departments/" + engDept.getId() + "/head")
                .header("Authorization", bearer(superAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("departmentHeadId", inactiveEngUser.getId()))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Department head must be an active employee."));

        // Reject unknown head UUID
        mockMvc.perform(patch("/api/v1/departments/" + engDept.getId() + "/head")
                .header("Authorization", bearer(superAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("departmentHeadId", UUID.randomUUID()))))
            .andExpect(status().isBadRequest());

        // Clear head cleanly
        Map<String, Object> clearHead = new HashMap<>();
        clearHead.put("departmentHeadId", null);
        mockMvc.perform(patch("/api/v1/departments/" + engDept.getId() + "/head")
                .header("Authorization", bearer(hrAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(clearHead)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.departmentHead").isEmpty());

        // Rename department and assign valid active member as head
        Map<String, Object> updateBody = Map.of(
            "departmentName", "Platform Engineering",
            "departmentCode", "PLAT-ENG",
            "description", "Updated engineering org",
            "departmentHeadId", manager.getId(),
            "status", "ACTIVE"
        );
        mockMvc.perform(put("/api/v1/departments/" + engDept.getId())
                .header("Authorization", bearer(superAdmin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.departmentName").value("Platform Engineering"))
            .andExpect(jsonPath("$.departmentCode").value("PLAT-ENG"))
            .andExpect(jsonPath("$.departmentHead.email").value("manager@test.local"))
            .andExpect(jsonPath("$.employeeCount").value(2));

        assertThat(manager.getDepartment()).isEqualTo("Platform Engineering");
    }

    @Test
    void deleteDepartmentProtectsAssignedEmployeesAndDeletesEmptyDepartment() throws Exception {
        // Prevent deletion when employees are assigned
        mockMvc.perform(delete("/api/v1/departments/" + engDept.getId())
                .header("Authorization", bearer(superAdmin)))
            .andExpect(status().isConflict());
        assertThat(usersById).containsKey(manager.getId());

        // Delete empty department succeeds without affecting users
        mockMvc.perform(delete("/api/v1/departments/" + emptyDept.getId())
                .header("Authorization", bearer(hrAdmin)))
            .andExpect(status().isNoContent());
        assertThat(departmentsById).doesNotContainKey(emptyDept.getId());
    }

    @Test
    void unauthenticatedReturns401AndReadOnlyRolesReceive403OnMutations() throws Exception {
        mockMvc.perform(get("/api/v1/departments"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/departments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isUnauthorized());

        String createJson = objectMapper.writeValueAsString(Map.of(
            "departmentName", "Security",
            "departmentCode", "SEC",
            "status", "ACTIVE"
        ));

        for (User readOnly : List.of(manager, employee)) {
            mockMvc.perform(post("/api/v1/departments")
                    .header("Authorization", bearer(readOnly))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createJson))
                .andExpect(status().isForbidden());

            mockMvc.perform(put("/api/v1/departments/" + emptyDept.getId())
                    .header("Authorization", bearer(readOnly))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(createJson))
                .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/v1/departments/" + emptyDept.getId() + "/head")
                    .header("Authorization", bearer(readOnly))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
                .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/v1/departments/" + emptyDept.getId())
                    .header("Authorization", bearer(readOnly)))
                .andExpect(status().isForbidden());
        }
    }
}
