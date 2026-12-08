package com.hrmspro.modules.dashboard.controller;

import com.hrmspro.modules.dashboard.dto.ActivityFeedItemResponse;
import com.hrmspro.modules.dashboard.dto.AttendanceTrendsResponse;
import com.hrmspro.modules.dashboard.dto.DashboardSummaryResponse;
import com.hrmspro.modules.dashboard.dto.DepartmentDistributionItem;
import com.hrmspro.modules.dashboard.dto.EmployeeGrowthResponse;
import com.hrmspro.modules.dashboard.dto.LeaveSummaryDashboardResponse;
import com.hrmspro.modules.dashboard.dto.UpcomingEventResponse;
import com.hrmspro.modules.dashboard.service.DashboardService;
import com.hrmspro.modules.department.dto.PageResponse;
import com.hrmspro.shared.security.AuthUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@SecurityRequirement(name = "bearerAuth")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    @PreAuthorize("isAuthenticated()")
    public DashboardSummaryResponse getSummary(@AuthenticationPrincipal AuthUserPrincipal principal) {
        return dashboardService.getSummary(principal);
    }

    @GetMapping("/attendance-trends")
    @PreAuthorize("isAuthenticated()")
    public AttendanceTrendsResponse getAttendanceTrends(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @RequestParam(required = false) Integer days,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return dashboardService.getAttendanceTrends(startDate, endDate, days, principal);
    }

    @GetMapping("/leave-summary")
    @PreAuthorize("isAuthenticated()")
    public LeaveSummaryDashboardResponse getLeaveSummary(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return dashboardService.getLeaveSummary(startDate, endDate, principal);
    }

    @GetMapping("/department-distribution")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public List<DepartmentDistributionItem> getDepartmentDistribution() {
        return dashboardService.getDepartmentDistribution();
    }

    @GetMapping("/employee-growth")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'HR_ADMIN')")
    public EmployeeGrowthResponse getEmployeeGrowth(@RequestParam(required = false) Integer months) {
        return dashboardService.getEmployeeGrowth(months);
    }

    @GetMapping("/recent-activity")
    @PreAuthorize("isAuthenticated()")
    public PageResponse<ActivityFeedItemResponse> getRecentActivity(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "8") int size,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return dashboardService.getRecentActivity(page, size, principal);
    }

    @GetMapping("/upcoming-events")
    @PreAuthorize("isAuthenticated()")
    public List<UpcomingEventResponse> getUpcomingEvents(
        @RequestParam(required = false) Integer days,
        @AuthenticationPrincipal AuthUserPrincipal principal
    ) {
        return dashboardService.getUpcomingEvents(days, principal);
    }
}
