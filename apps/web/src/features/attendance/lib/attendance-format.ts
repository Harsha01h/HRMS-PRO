import type { AttendanceStatus } from "@/types/attendance";

export const ATTENDANCE_STATUS_OPTIONS: Array<{ value: AttendanceStatus; label: string }> = [
  { value: "PRESENT", label: "Present" },
  { value: "LATE", label: "Late" },
  { value: "HALF_DAY", label: "Half Day" },
  { value: "ABSENT", label: "Absent" },
  { value: "ON_LEAVE", label: "On Leave" },
  { value: "HOLIDAY", label: "Holiday" },
  { value: "WEEKLY_OFF", label: "Weekly Off" },
];

export function formatAttendanceStatusLabel(status: AttendanceStatus | "NOT_CHECKED_IN"): string {
  if (status === "NOT_CHECKED_IN") {
    return "Not Checked In";
  }
  return status.replace(/_/g, " ");
}

export function getAttendanceStatusVariant(
  status: AttendanceStatus | "NOT_CHECKED_IN",
): "success" | "warning" | "danger" | "outline" | "default" {
  switch (status) {
    case "PRESENT":
      return "success";
    case "LATE":
    case "HALF_DAY":
      return "warning";
    case "ABSENT":
      return "danger";
    case "ON_LEAVE":
    case "HOLIDAY":
    case "WEEKLY_OFF":
      return "outline";
    default:
      return "default";
  }
}

export function formatMinutesDuration(minutes: number | null | undefined): string {
  if (minutes === null || minutes === undefined) {
    return "—";
  }
  const hrs = Math.floor(minutes / 60);
  const mins = minutes % 60;
  if (hrs === 0) {
    return `${mins}m`;
  }
  return `${hrs}h ${mins}m`;
}

export function formatTimeInZone(isoTimestamp: string | null | undefined, timeZone?: string): string {
  if (!isoTimestamp) {
    return "—";
  }
  const date = new Date(isoTimestamp);
  if (Number.isNaN(date.getTime())) {
    return "—";
  }
  try {
    return new Intl.DateTimeFormat("en-IN", {
      hour: "2-digit",
      minute: "2-digit",
      hour12: true,
      timeZone: timeZone || undefined,
    }).format(date);
  } catch {
    return new Intl.DateTimeFormat("en-IN", {
      hour: "2-digit",
      minute: "2-digit",
      hour12: true,
    }).format(date);
  }
}

export function formatDateTimeInZone(isoTimestamp: string | null | undefined, timeZone?: string): string {
  if (!isoTimestamp) {
    return "—";
  }
  const date = new Date(isoTimestamp);
  if (Number.isNaN(date.getTime())) {
    return "—";
  }
  try {
    return new Intl.DateTimeFormat("en-IN", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
      hour12: true,
      timeZone: timeZone || undefined,
    }).format(date);
  } catch {
    return date.toLocaleString();
  }
}

/**
 * Formats an ISO timestamp into `HH:mm` in the configured business timezone so
 * HR correction forms prefill existing values cleanly without losing timezone context.
 */
export function extractTimeInputValue(isoTimestamp: string | null | undefined, timeZone: string): string {
  if (!isoTimestamp) {
    return "";
  }
  const date = new Date(isoTimestamp);
  if (Number.isNaN(date.getTime())) {
    return "";
  }
  try {
    const parts = new Intl.DateTimeFormat("en-GB", {
      hour: "2-digit",
      minute: "2-digit",
      hour12: false,
      timeZone,
    }).formatToParts(date);
    const hour = parts.find((p) => p.type === "hour")?.value ?? "00";
    const minute = parts.find((p) => p.type === "minute")?.value ?? "00";
    return `${hour === "24" ? "00" : hour}:${minute}`;
  } catch {
    return "";
  }
}

/**
 * Combines `YYYY-MM-DD` and `HH:mm` with the resolved UTC offset for the configured business
 * timezone so submitted `OffsetDateTime` payloads preserve the exact business wall-clock time.
 */
export function buildOffsetTimestampForDateAndTime(
  dateIso: string,
  timeHm: string,
  timeZone: string,
): string | null {
  if (!dateIso || !timeHm) {
    return null;
  }
  const probe = new Date(`${dateIso}T${timeHm}:00Z`);
  if (Number.isNaN(probe.getTime())) {
    return null;
  }
  try {
    const tzParts = new Intl.DateTimeFormat("en-US", {
      timeZone,
      timeZoneName: "longOffset",
    }).formatToParts(probe);
    const offsetRaw = tzParts.find((p) => p.type === "timeZoneName")?.value ?? "GMT";
    const match = /GMT([+-]\d{2}:\d{2})/.exec(offsetRaw);
    const offset = match ? match[1] : "Z";
    return `${dateIso}T${timeHm}:00${offset}`;
  } catch {
    return `${dateIso}T${timeHm}:00Z`;
  }
}
