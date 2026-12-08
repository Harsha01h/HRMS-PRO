export type AttendanceStatus =
  | "PRESENT"
  | "ABSENT"
  | "LATE"
  | "HALF_DAY"
  | "ON_LEAVE"
  | "HOLIDAY"
  | "WEEKLY_OFF";

export type DayOfWeek =
  | "MONDAY"
  | "TUESDAY"
  | "WEDNESDAY"
  | "THURSDAY"
  | "FRIDAY"
  | "SATURDAY"
  | "SUNDAY";

export type AttendanceSortField =
  | "attendanceDate"
  | "checkInTime"
  | "totalWorkingMinutes"
  | "status"
  | "employeeName";

export type SortDirection = "asc" | "desc";

export interface AttendanceRecord {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentId: string | null;
  departmentName: string | null;
  attendanceDate: string;
  checkInTime: string | null;
  checkOutTime: string | null;
  totalWorkingMinutes: number | null;
  lateMinutes: number;
  earlyDepartureMinutes: number;
  status: AttendanceStatus;
  remarks: string | null;
  manuallyCorrected: boolean;
  correctionReason: string | null;
  correctedByUserId: string | null;
  correctedByName: string | null;
  correctedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface AttendancePolicy {
  policyKey: string;
  timezone: string;
  workStartTime: string;
  workEndTime: string;
  gracePeriodMinutes: number;
  minFullDayMinutes: number;
  minHalfDayMinutes: number;
  weeklyOffDays: DayOfWeek[];
  updatedAt: string | null;
}

export interface AttendancePolicyPayload {
  timezone: string;
  workStartTime: string;
  workEndTime: string;
  gracePeriodMinutes: number;
  minFullDayMinutes: number;
  minHalfDayMinutes: number;
  weeklyOffDays: DayOfWeek[];
}

export interface TodayAttendance {
  attendanceDate: string;
  timezone: string;
  checkedIn: boolean;
  checkedOut: boolean;
  canCheckIn: boolean;
  canCheckOut: boolean;
  displayStatus: AttendanceStatus | "NOT_CHECKED_IN";
  record: AttendanceRecord | null;
  policy: AttendancePolicy;
}

export interface AttendanceSummary {
  startDate: string;
  endDate: string;
  totalRecords: number;
  presentCount: number;
  lateCount: number;
  halfDayCount: number;
  absentCount: number;
  onLeaveCount: number;
  holidayCount: number;
  weeklyOffCount: number;
  totalWorkingMinutes: number;
  averageWorkingMinutes: number;
  attendancePercentage: number;
}

export interface AttendanceReportRow {
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentId: string | null;
  departmentName: string | null;
  totalRecords: number;
  presentCount: number;
  lateCount: number;
  halfDayCount: number;
  absentCount: number;
  onLeaveCount: number;
  holidayCount: number;
  weeklyOffCount: number;
  totalWorkingMinutes: number;
  averageWorkingMinutes: number;
  attendancePercentage: number;
}

export interface AttendancePageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface AttendanceReportResponse {
  summary: AttendanceSummary;
  employees: AttendancePageResponse<AttendanceReportRow>;
}

export interface MyAttendanceQueryParams {
  startDate?: string;
  endDate?: string;
  year?: number;
  month?: number;
  status?: AttendanceStatus | "ALL";
  page: number;
  size: number;
  sortBy?: AttendanceSortField;
  sortDir?: SortDirection;
}

export interface AdminAttendanceQueryParams extends MyAttendanceQueryParams {
  search?: string;
  departmentId?: string;
  employeeId?: string;
}

export interface AttendanceSummaryQueryParams {
  startDate?: string;
  endDate?: string;
  year?: number;
  month?: number;
  departmentId?: string;
  employeeId?: string;
}

export interface AttendanceReportQueryParams {
  startDate?: string;
  endDate?: string;
  year?: number;
  month?: number;
  departmentId?: string;
  search?: string;
  page: number;
  size: number;
}

export interface CorrectAttendancePayload {
  checkInTime: string | null;
  checkOutTime: string | null;
  status: AttendanceStatus;
  reason: string;
  remarks?: string | null;
}
