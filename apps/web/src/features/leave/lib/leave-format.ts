import type { LeaveStatus } from "@/types/leave";

export const LEAVE_STATUS_OPTIONS: Array<{ value: LeaveStatus; label: string }> = [
  { value: "PENDING", label: "Pending" },
  { value: "APPROVED", label: "Approved" },
  { value: "REJECTED", label: "Rejected" },
  { value: "CANCELLED", label: "Cancelled" },
];

export function getLeaveStatusVariant(
  status: LeaveStatus,
): "success" | "warning" | "danger" | "outline" {
  switch (status) {
    case "APPROVED":
      return "success";
    case "PENDING":
      return "warning";
    case "REJECTED":
      return "danger";
    default:
      return "outline";
  }
}

export function formatDaysCount(days: number | null | undefined): string {
  if (days === null || days === undefined) {
    return "0";
  }
  const normalized = Number(days.toFixed(1));
  return `${normalized} ${normalized === 1 ? "day" : "days"}`;
}

export function calculateInclusiveCalendarDays(startDate: string, endDate: string): number {
  if (!startDate || !endDate) {
    return 0;
  }
  const start = new Date(`${startDate}T00:00:00Z`);
  const end = new Date(`${endDate}T00:00:00Z`);
  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime()) || end < start) {
    return 0;
  }
  const diffDays = Math.round((end.getTime() - start.getTime()) / (1000 * 60 * 60 * 24));
  return diffDays + 1;
}
