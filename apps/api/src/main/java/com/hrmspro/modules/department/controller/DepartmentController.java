package com.hrmspro.modules.department.controller;

import com.hrmspro.modules.department.domain.DepartmentStatus;
import com.hrmspro.modules.department.dto.CreateDepartmentRequest;
import com.hrmspro.modules.department.dto.DepartmentEmployeeResponse;
import com.hrmspro.modules.department.dto.DepartmentResponse;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.department.dto.UpdateDepartmentHeadRequest;
import com.hrmspro.modules.department.dto.UpdateDepartmentRequest;
import com.hrmspro.modules.department.service.DepartmentService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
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
@RequestMapping("/api/v1/departments")
@SecurityRequirement(name = "bearerAuth")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(departmentService.createDepartment(request));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public PageResponse<DepartmentResponse> listDepartments(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) DepartmentStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "departmentName") String sortBy,
        @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return departmentService.listDepartments(search, status, page, size, sortBy, sortDir);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public DepartmentResponse getDepartment(@PathVariable UUID id) {
        return departmentService.getDepartment(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DepartmentResponse updateDepartment(
        @PathVariable UUID id,
        @Valid @RequestBody UpdateDepartmentRequest request
    ) {
        return departmentService.updateDepartment(id, request);
    }

    @PatchMapping("/{id}/head")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public DepartmentResponse updateDepartmentHead(
        @PathVariable UUID id,
        @RequestBody UpdateDepartmentHeadRequest request
    ) {
        return departmentService.updateDepartmentHead(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<Void> deleteDepartment(@PathVariable UUID id) {
        departmentService.deleteDepartment(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/employees")
    @PreAuthorize("isAuthenticated()")
    public List<DepartmentEmployeeResponse> getDepartmentEmployees(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return departmentService.getDepartmentEmployees(id, principal);
    }
}
