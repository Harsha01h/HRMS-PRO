import type { AttendanceStatus } from "@/types/attendance";
import type { EmploymentStatus, EmploymentType } from "@/types/employee";
import type { LeaveStatus } from "@/types/leave";

export interface TeamMemberItem {
  employeeId: string;
  employeeCode: string;
  fullName: string;
  designation: string;
  departmentId: string | null;
  departmentName: string;
  email: string;
  phoneNumber: string;
  workLocation: string | null;
  employmentType: EmploymentType;
  employmentStatus: EmploymentStatus;
  dateOfJoining: string;
  reportingManagerId: string | null;
  reportingManagerName: string | null;
  directReport: boolean;
  directReportsCount: number;
  todayAttendanceStatus: string;
}

export interface HierarchyNode {
  employeeId: string;
  employeeCode: string;
  fullName: string;
  designation: string;
  departmentName: string;
  employmentStatus: EmploymentStatus;
  depth: number;
  children: HierarchyNode[];
}

export interface TeamHierarchyResponse {
  root: HierarchyNode | null;
  totalNodesInHierarchy: number;
  maxDepth: number;
  circularCycleDetected: boolean;
}

export interface TeamCelebrationItem {
  employeeId: string;
  employeeCode: string;
  fullName: string;
  departmentName: string;
  celebrationType: "BIRTHDAY" | "WORK_ANNIVERSARY";
  monthDayLabel: string;
  upcomingDate: string;
  yearsCompleted: number | null;
}

export interface TeamSummary {
  businessDate: string;
  totalTeamMembers: number;
  directReportsCount: number;
  activeTeamMembers: number;
  presentTodayCount: number;
  lateTodayCount: number;
  halfDayTodayCount: number;
  absentTodayCount: number;
  onLeaveTodayCount: number;
  notCheckedInCount: number;
  pendingLeaveApprovalsCount: number;
  upcomingCelebrations: TeamCelebrationItem[];
}

export interface TeamAttendanceResponse {
  startDate: string;
  endDate: string;
  teamAttendanceRatePercentage: number;
  averageWorkingHoursPerShift: number;
  todayRoster: Array<{
    employeeId: string;
    employeeCode: string;
    fullName: string;
    designation: string;
    departmentName: string;
    status: AttendanceStatus | null;
    checkInTime: string | null;
    checkOutTime: string | null;
    totalWorkingMinutes: number | null;
    lateMinutes: number | null;
  }>;
  dailyTrends: Array<{
    date: string;
    presentCount: number;
    lateCount: number;
    halfDayCount: number;
    absentCount: number;
    onLeaveCount: number;
    attendanceRatePercentage: number;
  }>;
}

export interface TeamLeaveItem {
  leaveRequestId: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  leaveTypeName: string;
  startDate: string;
  endDate: string;
  totalDays: number;
  halfDay: boolean;
  status: LeaveStatus;
  reason: string;
}

export interface TeamLeaveResponse {
  startDate: string;
  endDate: string;
  pendingCount: number;
  approvedInWindowCount: number;
  pendingApprovals: TeamLeaveItem[];
  teamCalendar: TeamLeaveItem[];
}
