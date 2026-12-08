package com.hrmspro.modules.leave.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import com.hrmspro.modules.leave.dto.CancelLeaveRequest;
import com.hrmspro.modules.leave.dto.CreateLeaveRequest;
import com.hrmspro.modules.leave.dto.LeaveBalanceResponse;
import com.hrmspro.modules.leave.dto.LeaveRequestResponse;
import com.hrmspro.modules.leave.dto.ReviewLeaveRequest;
import com.hrmspro.modules.leave.service.LeaveService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/leaves")
@SecurityRequirement(name = "bearerAuth")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LeaveRequestResponse> applyLeave(
        @Valid @RequestBody CreateLeaveRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(leaveService.applyLeave(request, principal));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<LeaveRequestResponse> getMyRequests(
        @RequestParam(required = false) LeaveStatus status,
        @RequestParam(required = false) UUID leaveTypeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) String search,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.getMyRequests(
            status,
            leaveTypeId,
            startDate,
            endDate,
            search,
            page,
            size,
            principal
        );
    }

    @GetMapping("/my/{id}")
    @PreAuthorize("isAuthenticated()")
    public LeaveRequestResponse getMyRequest(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.getMyRequest(id, principal);
    }

    @GetMapping("/my/balance")
    @PreAuthorize("isAuthenticated()")
    public List<LeaveBalanceResponse> getMyBalances(
        @RequestParam(required = false) Integer year,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.getMyBalances(year, principal);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public LeaveRequestResponse cancelLeave(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) CancelLeaveRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.cancelLeave(id, request, principal);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<LeaveRequestResponse> getPendingRequests(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID leaveTypeId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.getPendingRequests(
            search,
            departmentId,
            leaveTypeId,
            page,
            size,
            principal
        );
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public PageResponse<LeaveRequestResponse> listRequests(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID employeeId,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID leaveTypeId,
        @RequestParam(required = false) LeaveStatus status,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.listRequests(
            search,
            employeeId,
            departmentId,
            leaveTypeId,
            status,
            startDate,
            endDate,
            page,
            size,
            principal
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public LeaveRequestResponse getRequestById(
        @PathVariable UUID id,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.getRequestById(id, principal);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public LeaveRequestResponse approveLeave(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) ReviewLeaveRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.approveLeave(id, request, principal);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN', 'SENIOR_MANAGER')")
    public LeaveRequestResponse rejectLeave(
        @PathVariable UUID id,
        @Valid @RequestBody(required = false) ReviewLeaveRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.rejectLeave(id, request, principal);
    }
}
