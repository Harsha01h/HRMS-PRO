export type LeaveStatus = "PENDING" | "APPROVED" | "REJECTED" | "CANCELLED";

export type HalfDaySession = "FIRST_HALF" | "SECOND_HALF";

export interface LeaveType {
  id: string;
  name: string;
  code: string;
  description: string | null;
  defaultAnnualAllowance: number;
  maximumConsecutiveDays: number | null;
  paid: boolean;
  halfDayAllowed: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface LeaveTypePayload {
  name: string;
  code: string;
  description?: string;
  defaultAnnualAllowance: number;
  maximumConsecutiveDays?: number | null;
  paid: boolean;
  halfDayAllowed: boolean;
  active: boolean;
}

export interface LeaveRequestItem {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentId: string | null;
  departmentName: string | null;
  leaveTypeId: string;
  leaveTypeCode: string;
  leaveTypeName: string;
  paid: boolean;
  startDate: string;
  endDate: string;
  totalDays: number;
  halfDay: boolean;
  halfDaySession: HalfDaySession | null;
  reason: string;
  status: LeaveStatus;
  reviewedByUserId: string | null;
  reviewedByName: string | null;
  reviewedAt: string | null;
  reviewerComments: string | null;
  cancelledAt: string | null;
  cancellationReason: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface CreateLeavePayload {
  leaveTypeId: string;
  startDate: string;
  endDate: string;
  halfDay: boolean;
  halfDaySession: HalfDaySession | null;
  reason: string;
}

export interface LeaveBalance {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentId: string | null;
  departmentName: string | null;
  leaveTypeId: string;
  leaveTypeCode: string;
  leaveTypeName: string;
  paid: boolean;
  year: number;
  allocatedDays: number;
  usedDays: number;
  pendingDays: number;
  remainingDays: number;
  availableDays: number;
  lastAdjustmentReason: string | null;
  lastAdjustedByName: string | null;
  lastAdjustedAt: string | null;
}

export interface AdjustLeaveBalancePayload {
  allocatedDays: number;
  usedDays: number;
  reason: string;
}

export interface LeavePageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface MyLeaveQueryParams {
  status?: LeaveStatus | "ALL";
  leaveTypeId?: string;
  startDate?: string;
  endDate?: string;
  search?: string;
  page: number;
  size: number;
}

export interface PendingLeaveQueryParams {
  search?: string;
  departmentId?: string;
  leaveTypeId?: string;
  page: number;
  size: number;
}

export interface AdminLeaveQueryParams extends MyLeaveQueryParams {
  employeeId?: string;
  departmentId?: string;
}

export interface LeaveBalanceQueryParams {
  search?: string;
  employeeId?: string;
  departmentId?: string;
  leaveTypeId?: string;
  year?: number;
  page: number;
  size: number;
}
