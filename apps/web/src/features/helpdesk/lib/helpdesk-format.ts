import type { BadgeProps } from "@/components/ui/badge";
import { extractApiError } from "@/features/departments/lib/api-error";
import type { ConfidentialityLevel, TicketPriority, TicketStatus } from "@/types/helpdesk";

export function getHelpdeskErrorMessage(error: unknown, fallback = "Unable to complete helpdesk action") {
  return extractApiError(error, fallback).message;
}

export function getTicketStatusVariant(status: TicketStatus): BadgeProps["variant"] {
  switch (status) {
    case "RESOLVED":
    case "CLOSED":
      return "success";
    case "IN_PROGRESS":
    case "ASSIGNED":
    case "WAITING_FOR_EMPLOYEE":
    case "REOPENED":
      return "warning";
    case "OPEN":
      return "default";
    case "CANCELLED":
    default:
      return "outline";
  }
}

export function getTicketPriorityVariant(priority: TicketPriority): BadgeProps["variant"] {
  switch (priority) {
    case "URGENT":
    case "HIGH":
      return "danger";
    case "MEDIUM":
      return "warning";
    case "LOW":
    default:
      return "outline";
  }
}

export function formatConfidentialityLabel(level: ConfidentialityLevel) {
  switch (level) {
    case "CONFIDENTIAL_PAYROLL":
      return "Confidential Payroll";
    case "RESTRICTED_HR":
      return "Restricted HR";
    case "DEPARTMENT_SCOPED":
      return "Department Scoped";
    case "STANDARD":
    default:
      return "Standard";
  }
}

export function formatMinutesLabel(minutes: number) {
  const abs = Math.abs(minutes);
  const h = Math.floor(abs / 60);
  const m = abs % 60;
  const text = h > 0 ? `${h}h ${m}m` : `${m}m`;
  return minutes < 0 ? `Overdue by ${text}` : `${text} left`;
}
