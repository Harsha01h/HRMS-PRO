package com.hrmspro.modules.leave.controller;

import com.hrmspro.modules.leave.dto.LeaveTypeRequest;
import com.hrmspro.modules.leave.dto.LeaveTypeResponse;
import com.hrmspro.modules.leave.service.LeaveService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/leave-types")
@SecurityRequirement(name = "bearerAuth")
public class LeaveTypeController {

    private final LeaveService leaveService;

    public LeaveTypeController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<LeaveTypeResponse> listLeaveTypes(
        @RequestParam(defaultValue = "false") boolean includeInactive,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.listLeaveTypes(includeInactive, principal);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public ResponseEntity<LeaveTypeResponse> createLeaveType(@Valid @RequestBody LeaveTypeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveService.createLeaveType(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public LeaveTypeResponse updateLeaveType(
        @PathVariable UUID id,
        @Valid @RequestBody LeaveTypeRequest request
    ) {
        return leaveService.updateLeaveType(id, request);
    }
}
