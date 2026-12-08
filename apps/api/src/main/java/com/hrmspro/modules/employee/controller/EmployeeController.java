package com.hrmspro.modules.employee.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.employee.dto.CreateEmployeeRequest;
import com.hrmspro.modules.employee.dto.EmployeeProfileResponse;
import com.hrmspro.modules.employee.dto.EmployeeResponse;
import com.hrmspro.modules.employee.dto.UpdateEmployeeRequest;
import com.hrmspro.modules.employee.dto.UpdateEmployeeStatusRequest;
import com.hrmspro.modules.employee.dto.UpdateSelfProfileRequest;
import com.hrmspro.modules.employee.service.EmployeeService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/employees")
@SecurityRequirement(name = "bearerAuth")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<EmployeeResponse> createEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.createEmployee(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<EmployeeResponse> listEmployees(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) String designation,
        @RequestParam(required = false) EmploymentType employmentType,
        @RequestParam(required = false) EmploymentStatus employmentStatus,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate joinedFrom,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate joinedTo,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "name") String sortBy,
        @RequestParam(defaultValue = "asc") String sortDir,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return employeeService.listEmployees(
            search,
            departmentId,
            designation,
            employmentType,
            employmentStatus,
            joinedFrom,
            joinedTo,
            page,
            size,
            sortBy,
            sortDir,
            principal
        );
    }

    @GetMapping("/me/profile")
    @PreAuthorize("isAuthenticated()")
    public EmployeeProfileResponse getMyProfile(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return employeeService.getMyProfile(principal);
    }

    @PutMapping("/me/profile")
    @PreAuthorize("isAuthenticated()")
    public EmployeeProfileResponse updateMyProfile(
        @Valid @RequestBody UpdateSelfProfileRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return employeeService.updateMyProfile(request, principal);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public EmployeeResponse getEmployee(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return employeeService.getEmployee(id, principal);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public EmployeeResponse updateEmployee(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateEmployeeRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return employeeService.updateEmployee(id, request, principal);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public EmployeeResponse updateEmployeeStatus(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateEmployeeStatusRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return employeeService.updateEmployeeStatus(id, request, principal);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<Void> deleteEmployee(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        employeeService.deactivateEmployee(id, principal);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/profile")
    @PreAuthorize("isAuthenticated()")
    public EmployeeProfileResponse getEmployeeProfile(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return employeeService.getEmployeeProfile(id, principal);
    }
}
