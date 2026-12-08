export type NotificationType =
  | "LEAVE_REQUESTED"
  | "LEAVE_APPROVED"
  | "LEAVE_REJECTED"
  | "LEAVE_CANCELLED"
  | "ATTENDANCE_CORRECTED"
  | "EMPLOYEE_CREATED"
  | "EMPLOYEE_STATUS_CHANGED"
  | "DEPARTMENT_UPDATED"
  | "SYSTEM";

export interface NotificationItem {
  id: string;
  title: string;
  message: string;
  notificationType: NotificationType;
  read: boolean;
  readAt: string | null;
  relatedEntityType: string | null;
  relatedEntityId: string | null;
  actionUrl: string | null;
  createdAt: string;
}

export interface NotificationPageResponse {
  items: NotificationItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface UnreadCountResponse {
  unreadCount: number;
}
