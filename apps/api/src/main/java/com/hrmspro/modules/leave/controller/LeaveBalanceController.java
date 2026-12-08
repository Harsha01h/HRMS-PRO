package com.hrmspro.modules.leave.controller;

import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.modules.leave.dto.AdjustLeaveBalanceRequest;
import com.hrmspro.modules.leave.dto.LeaveBalanceResponse;
import com.hrmspro.modules.leave.service.LeaveService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/leave-balances")
@SecurityRequirement(name = "bearerAuth")
public class LeaveBalanceController {

    private final LeaveService leaveService;

    public LeaveBalanceController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public PageResponse<LeaveBalanceResponse> listLeaveBalances(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID employeeId,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID leaveTypeId,
        @RequestParam(required = false) Integer year,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size
    ) {
        return leaveService.listLeaveBalances(
            search,
            employeeId,
            departmentId,
            leaveTypeId,
            year,
            page,
            size
        );
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public LeaveBalanceResponse adjustLeaveBalance(
        @PathVariable UUID id,
        @Valid @RequestBody AdjustLeaveBalanceRequest request,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return leaveService.adjustLeaveBalance(id, request, principal);
    }
}
