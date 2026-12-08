export type TicketPriority = "LOW" | "MEDIUM" | "HIGH" | "URGENT";

export type TicketStatus =
  | "OPEN"
  | "ASSIGNED"
  | "IN_PROGRESS"
  | "WAITING_FOR_EMPLOYEE"
  | "RESOLVED"
  | "CLOSED"
  | "REOPENED"
  | "CANCELLED";

export type ConfidentialityLevel =
  | "STANDARD"
  | "DEPARTMENT_SCOPED"
  | "RESTRICTED_HR"
  | "CONFIDENTIAL_PAYROLL";

export type MessageType = "REPLY" | "INTERNAL_NOTE" | "SYSTEM_EVENT";
export type MessageVisibility = "PARTICIPANTS" | "SUPPORT_ONLY";
export type SlaCalendarType = "ELAPSED_24X7";
export type EscalationStatus = "ACTIVE" | "ACKNOWLEDGED" | "RESOLVED";

export type RelatedEntityType =
  | "ATTENDANCE_RECORD"
  | "LEAVE_REQUEST"
  | "PAYROLL_RECORD"
  | "PAYSLIP"
  | "DOCUMENT";

export interface SlaPolicyItem {
  id: string;
  name: string;
  description: string | null;
  priority: TicketPriority;
  firstResponseMinutes: number;
  resolutionMinutes: number;
  calendarType: SlaCalendarType;
  pauseOnWaitingForEmployee: boolean;
  escalationEnabled: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface SlaPolicyPayload {
  name: string;
  description?: string;
  priority: TicketPriority;
  firstResponseMinutes: number;
  resolutionMinutes: number;
  calendarType: SlaCalendarType;
  pauseOnWaitingForEmployee: boolean;
  escalationEnabled: boolean;
  active: boolean;
}

export interface SupportGroupItem {
  id: string;
  name: string;
  code: string;
  description: string | null;
  departmentId: string | null;
  departmentName: string | null;
  groupLeadEmployeeId: string | null;
  groupLeadName: string | null;
  members: Array<{
    employeeId: string;
    employeeCode: string;
    fullName: string;
    departmentName: string;
  }>;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface SupportGroupPayload {
  name: string;
  code: string;
  description?: string;
  departmentId?: string;
  groupLeadEmployeeId?: string;
  memberEmployeeIds: string[];
  active: boolean;
}

export interface TicketCategoryItem {
  id: string;
  name: string;
  code: string;
  description: string | null;
  defaultPriority: TicketPriority;
  assignedDepartmentId: string | null;
  assignedDepartmentName: string | null;
  defaultSupportGroupId: string | null;
  defaultSupportGroupName: string | null;
  slaPolicyId: string | null;
  slaPolicyName: string | null;
  confidentialityLevel: ConfidentialityLevel;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface TicketCategoryPayload {
  name: string;
  code: string;
  description?: string;
  defaultPriority: TicketPriority;
  assignedDepartmentId?: string;
  defaultSupportGroupId?: string;
  slaPolicyId?: string;
  confidentialityLevel: ConfidentialityLevel;
  active: boolean;
}

export interface TicketItem {
  id: string;
  ticketNumber: string;
  subject: string;
  description: string;
  categoryId: string;
  categoryCode: string;
  categoryName: string;
  priority: TicketPriority;
  status: TicketStatus;
  requesterEmployeeId: string;
  requesterEmployeeCode: string;
  requesterName: string;
  requesterDepartmentName: string;
  createdByUserId: string;
  createdByName: string;
  assignedToEmployeeId: string | null;
  assignedToEmployeeCode: string | null;
  assignedToName: string | null;
  assignedGroupId: string | null;
  assignedGroupName: string | null;
  relatedEntityType: RelatedEntityType | null;
  relatedEntityId: string | null;
  relatedRecordLabel: string | null;
  confidentialityLevel: ConfidentialityLevel;
  slaPolicyName: string | null;
  slaCalendarType: SlaCalendarType;
  slaPauseOnWaiting: boolean;
  firstResponseMinutesTarget: number;
  resolutionMinutesTarget: number;
  firstResponseDueAt: string;
  resolutionDueAt: string;
  firstRespondedAt: string | null;
  firstResponseBreached: boolean;
  resolutionBreached: boolean;
  firstResponseOverdueNow: boolean;
  resolutionOverdueNow: boolean;
  firstResponseRemainingMinutes: number;
  resolutionRemainingMinutes: number;
  slaPaused: boolean;
  totalPausedSeconds: number;
  resolvedAt: string | null;
  closedAt: string | null;
  reopenedAt: string | null;
  reopenCount: number;
  resolutionSummary: string | null;
  cancellationReason: string | null;
  escalationLevel: number;
  createdAt: string;
  updatedAt: string;
  version: number;
}

export interface TicketMessageItem {
  id: string;
  ticketId: string;
  authorUserId: string;
  authorName: string;
  authorRoleLabel: string;
  message: string;
  messageType: MessageType;
  visibility: MessageVisibility;
  createdAt: string;
  updatedAt: string;
}

export interface TicketAttachmentItem {
  id: string;
  ticketId: string;
  messageId: string | null;
  uploadedByUserId: string;
  uploadedByName: string;
  originalFileName: string;
  contentType: string;
  fileSize: number;
  checksum: string;
  scanNote: string;
  createdAt: string;
}

export interface TicketHistoryItem {
  id: string;
  action: string;
  previousValue: string | null;
  newValue: string | null;
  performedByUserId: string | null;
  performedByName: string | null;
  reason: string | null;
  performedAt: string;
}

export interface TicketEscalationItem {
  id: string;
  escalationLevel: number;
  escalationKind: string;
  escalationReason: string;
  escalatedToUserId: string | null;
  escalatedToName: string | null;
  escalatedAt: string;
  acknowledgedAt: string | null;
  status: EscalationStatus;
}

export interface TicketFeedbackItem {
  id: string;
  ticketId: string;
  ticketNumber: string;
  submittedByUserId: string;
  submittedByName: string;
  rating: number;
  comments: string | null;
  submittedAt: string;
}

export interface TicketDetail {
  ticket: TicketItem;
  attachments: TicketAttachmentItem[];
  history: TicketHistoryItem[];
  escalations: TicketEscalationItem[];
  feedback: TicketFeedbackItem | null;
  viewerIsSupportStaff: boolean;
  viewerIsRequester: boolean;
  canSubmitFeedback: boolean;
  canReopen: boolean;
  relatedNavigationPath: string | null;
}

export interface HelpdeskSummary {
  totalAuthorizedTickets: number;
  openTickets: number;
  assignedTickets: number;
  inProgressTickets: number;
  waitingForEmployeeTickets: number;
  resolvedTickets: number;
  closedTickets: number;
  overdueTickets: number;
  averageResolutionMinutes: number;
  resolvedEvaluatedCount: number;
  slaCompliancePercentage: number;
  averageSatisfactionRating: number | null;
  feedbackCount: number;
}

export interface HelpdeskStatusReport {
  totalTickets: number;
  byStatus: Array<{ status: string; count: number }>;
  byPriority: Array<{ priority: string; count: number }>;
  dailyVolume: Array<{ date: string; createdCount: number; resolvedCount: number }>;
}

export interface HelpdeskCategoryReportItem {
  categoryCode: string;
  categoryName: string;
  totalTickets: number;
  openOrActiveCount: number;
  resolvedOrClosedCount: number;
  breachedCount: number;
}

export interface HelpdeskSlaReport {
  metricDefinition: string;
  totalTickets: number;
  activeUnresolvedTickets: number;
  activeOverdueTickets: number;
  resolvedOrClosedTickets: number;
  firstResponseEvaluatedCount: number;
  firstResponseExcludedMissingCount: number;
  averageFirstResponseMinutes: number;
  firstResponseSlaMetCount: number;
  firstResponseCompliancePercentage: number;
  resolutionEvaluatedCount: number;
  resolutionExcludedMissingCount: number;
  averageResolutionMinutes: number;
  resolutionSlaMetCount: number;
  resolutionCompliancePercentage: number;
  reopenedCount: number;
  reopenedPercentage: number;
}

export interface HelpdeskAgentPerformanceItem {
  agentCode: string;
  agentName: string;
  groupNames: string;
  totalAssignedTickets: number;
  activeAssignedTickets: number;
  resolvedOrClosedTickets: number;
  breachedTickets: number;
  averageResolutionMinutes: number;
  averageSatisfactionRating: number | null;
}

export interface HelpdeskSatisfactionReport {
  totalFeedbackCount: number;
  averageRating: number;
  rating5Count: number;
  rating4Count: number;
  rating3Count: number;
  rating2Count: number;
  rating1Count: number;
  authorizedFeedbackItems: TicketFeedbackItem[];
}
