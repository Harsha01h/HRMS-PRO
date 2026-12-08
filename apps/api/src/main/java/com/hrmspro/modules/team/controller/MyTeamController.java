package com.hrmspro.modules.team.controller;

import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.team.dto.MyTeamDtos;
import com.hrmspro.modules.team.service.MyTeamService;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/team")
@SecurityRequirement(name = "bearerAuth")
public class MyTeamController {

    private final MyTeamService myTeamService;

    public MyTeamController(MyTeamService myTeamService) {
        this.myTeamService = myTeamService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SENIOR_MANAGER', 'HR_ADMIN', 'SUPER_ADMIN')")
    public List<MyTeamDtos.TeamMemberItem> listTeamMembers(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) EmploymentStatus employmentStatus,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) Boolean directOnly,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return myTeamService.listTeamMembers(search, employmentStatus, departmentId, directOnly, principal);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SENIOR_MANAGER', 'HR_ADMIN', 'SUPER_ADMIN')")
    public MyTeamDtos.TeamSummaryResponse getSummary(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return myTeamService.getTeamSummary(principal);
    }

    @GetMapping("/hierarchy")
    @PreAuthorize("hasAnyRole('SENIOR_MANAGER', 'HR_ADMIN', 'SUPER_ADMIN')")
    public MyTeamDtos.TeamHierarchyResponse getHierarchy(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return myTeamService.getTeamHierarchy(principal);
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasAnyRole('SENIOR_MANAGER', 'HR_ADMIN', 'SUPER_ADMIN')")
    public MyTeamDtos.TeamAttendanceResponse getTeamAttendance(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return myTeamService.getTeamAttendance(startDate, endDate, principal);
    }

    @GetMapping("/leaves")
    @PreAuthorize("hasAnyRole('SENIOR_MANAGER', 'HR_ADMIN', 'SUPER_ADMIN')")
    public MyTeamDtos.TeamLeaveResponse getTeamLeaves(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return myTeamService.getTeamLeaves(startDate, endDate, principal);
    }
}
