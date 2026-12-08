package com.hrmspro.modules.team.dto;

import com.hrmspro.modules.attendance.domain.AttendanceStatus;
import com.hrmspro.modules.employee.domain.EmploymentStatus;
import com.hrmspro.modules.employee.domain.EmploymentType;
import com.hrmspro.modules.leave.domain.LeaveStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class MyTeamDtos {

    private MyTeamDtos() {
    }

    public record TeamMemberItem(
        UUID employeeId,
        String employeeCode,
        String fullName,
        String designation,
        UUID departmentId,
        String departmentName,
        String email,
        String phoneNumber,
        String workLocation,
        EmploymentType employmentType,
        EmploymentStatus employmentStatus,
        LocalDate dateOfJoining,
        UUID reportingManagerId,
        String reportingManagerName,
        boolean directReport,
        int directReportsCount,
        String todayAttendanceStatus
    ) {
    }

    public record HierarchyNode(
        UUID employeeId,
        String employeeCode,
        String fullName,
        String designation,
        String departmentName,
        EmploymentStatus employmentStatus,
        int depth,
        List<HierarchyNode> children
    ) {
    }

    public record TeamHierarchyResponse(
        HierarchyNode root,
        int totalNodesInHierarchy,
        int maxDepth,
        boolean circularCycleDetected
    ) {
    }

    public record TeamCelebrationItem(
        UUID employeeId,
        String employeeCode,
        String fullName,
        String departmentName,
        String celebrationType,
        String monthDayLabel,
        LocalDate upcomingDate,
        Integer yearsCompleted
    ) {
    }

    public record TeamSummaryResponse(
        LocalDate businessDate,
        long totalTeamMembers,
        long directReportsCount,
        long activeTeamMembers,
        long presentTodayCount,
        long lateTodayCount,
        long halfDayTodayCount,
        long absentTodayCount,
        long onLeaveTodayCount,
        long notCheckedInCount,
        long pendingLeaveApprovalsCount,
        List<TeamCelebrationItem> upcomingCelebrations
    ) {
    }

    public record TeamDailyAttendancePoint(
        LocalDate date,
        long presentCount,
        long lateCount,
        long halfDayCount,
        long absentCount,
        long onLeaveCount,
        double attendanceRatePercentage
    ) {
    }

    public record TeamMemberAttendanceToday(
        UUID employeeId,
        String employeeCode,
        String fullName,
        String designation,
        String departmentName,
        AttendanceStatus status,
        String checkInTime,
        String checkOutTime,
        Integer totalWorkingMinutes,
        Integer lateMinutes
    ) {
    }

    public record TeamAttendanceResponse(
        LocalDate startDate,
        LocalDate endDate,
        double teamAttendanceRatePercentage,
        double averageWorkingHoursPerShift,
        List<TeamMemberAttendanceToday> todayRoster,
        List<TeamDailyAttendancePoint> dailyTrends
    ) {
    }

    public record TeamLeaveItem(
        UUID leaveRequestId,
        UUID employeeId,
        String employeeCode,
        String employeeName,
        String departmentName,
        String leaveTypeName,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal totalDays,
        boolean halfDay,
        LeaveStatus status,
        String reason
    ) {
    }

    public record TeamLeaveResponse(
        LocalDate startDate,
        LocalDate endDate,
        long pendingCount,
        long approvedInWindowCount,
        List<TeamLeaveItem> pendingApprovals,
        List<TeamLeaveItem> teamCalendar
    ) {
    }
}
