import type { AttendanceStatus } from "./attendance";
import type { LeaveBalance } from "./leave";
import type { Role } from "./user";

export interface AdminMetrics {
  totalEmployees: number;
  activeEmployees: number;
  inactiveEmployees: number;
  terminatedEmployees: number;
  onLeaveStatusEmployees: number;
  totalDepartments: number;
  activeDepartments: number;
  presentToday: number;
  onTimeToday: number;
  lateToday: number;
  halfDayToday: number;
  absentToday: number;
  onLeaveToday: number;
  attendanceRateAvailable: boolean;
  attendancePercentage: number;
  pendingLeaveRequests: number;
  approvedLeaveRequests: number;
  rejectedLeaveRequests: number;
  recentEmployeeAdditions: number;
  latestPayrollPeriod: string | null;
  latestPayrollStatus: string | null;
  latestPayrollEmployees: number;
  payrollActionRequired: boolean;
  openJobsCount: number;
  openVacanciesCount: number;
  pendingOffersCount: number;
  monthlyHiresCount: number;
  pendingDocumentVerificationsCount: number;
  expiringDocumentsCount: number;
  expiredDocumentsCount: number;
  overdueDocumentRequestsCount: number;
  openSupportTicketsCount: number;
  urgentSupportTicketsCount: number;
  overdueSupportTicketsCount: number;
  slaBreachedTicketsCount: number;
}

export interface ManagerMetrics {
  teamSize: number;
  activeTeamMembers: number;
  presentToday: number;
  onTimeToday: number;
  lateToday: number;
  halfDayToday: number;
  absentToday: number;
  onLeaveToday: number;
  attendanceRateAvailable: boolean;
  attendancePercentage: number;
  pendingTeamLeaveApprovals: number;
  approvedTeamLeaves: number;
  rejectedTeamLeaves: number;
}

export interface EmployeeMetrics {
  employeeCode: string;
  fullName: string;
  departmentName: string;
  designation: string;
  todayAttendanceStatus: AttendanceStatus | null;
  checkedIn: boolean;
  checkedOut: boolean;
  canCheckIn: boolean;
  canCheckOut: boolean;
  checkInTime: string | null;
  checkOutTime: string | null;
  totalWorkingMinutes: number | null;
  lateMinutes: number | null;
  monthlyPresentDays: number;
  monthlyLateDays: number;
  monthlyHalfDays: number;
  monthlyAbsentDays: number;
  monthlyOnLeaveDays: number;
  monthlyRateAvailable: boolean;
  monthlyAttendancePercentage: number;
  pendingLeaveRequests: number;
  approvedLeaveRequests: number;
  rejectedLeaveRequests: number;
  leaveBalances: LeaveBalance[];
  latestPublishedPayslipId: string | null;
  latestPublishedPayslipNumber: string | null;
  latestPublishedPayslipPeriod: string | null;
  upcomingAssignedInterviewsCount: number;
  pendingDocumentRequestsCount: number;
  rejectedDocumentsCount: number;
  expiringDocumentsCount: number;
  pendingPolicyAcknowledgmentsCount: number;
  myOpenTicketsCount: number;
  myWaitingReplyTicketsCount: number;
  myRecentlyResolvedTicketsCount: number;
}

export interface DashboardSummary {
  role: Role;
  timezone: string;
  today: string;
  adminMetrics: AdminMetrics | null;
  managerMetrics: ManagerMetrics | null;
  employeeMetrics: EmployeeMetrics | null;
}

export interface AttendanceTrendPoint {
  date: string;
  presentCount: number;
  lateCount: number;
  halfDayCount: number;
  absentCount: number;
  onLeaveCount: number;
  averageWorkingHours: number;
  attendancePercentage: number;
}

export interface AttendanceTrends {
  startDate: string;
  endDate: string;
  totalPresent: number;
  totalLate: number;
  totalHalfDay: number;
  totalAbsent: number;
  totalOnLeave: number;
  averageWorkingHours: number;
  attendancePercentage: number;
  points: AttendanceTrendPoint[];
}

export interface LeaveSummaryDashboard {
  startDate: string;
  endDate: string;
  pendingCount: number;
  approvedCount: number;
  rejectedCount: number;
  cancelledCount: number;
  byType: Array<{
    leaveTypeCode: string;
    leaveTypeName: string;
    requestCount: number;
    totalDays: number;
  }>;
}

export interface DepartmentDistributionItem {
  departmentCode: string;
  departmentName: string;
  totalEmployees: number;
  activeEmployees: number;
}

export interface EmployeeGrowthResponse {
  totalEmployees: number;
  points: Array<{
    month: string;
    newJoiners: number;
    cumulativeEmployees: number;
  }>;
}

export interface ActivityFeedItem {
  id: string;
  eventType: string;
  title: string;
  description: string;
  actorName: string | null;
  relatedEntityType: string | null;
  relatedEntityId: string | null;
  actionUrl: string | null;
  occurredAt: string;
}

export interface ActivityFeedPageResponse {
  items: ActivityFeedItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface UpcomingEventItem {
  id: string;
  title: string;
  subtitle: string;
  startDate: string;
  endDate: string;
  totalDays: number;
  departmentName: string;
  actionUrl: string;
}
