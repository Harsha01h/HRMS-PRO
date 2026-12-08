import { Badge } from "@/components/ui/badge";
import { Drawer, DrawerContent } from "@/components/ui/drawer";
import { formatDate } from "@/lib/utils";
import type { AttendanceRecord } from "@/types/attendance";
import {
  formatAttendanceStatusLabel,
  formatDateTimeInZone,
  formatMinutesDuration,
  formatTimeInZone,
  getAttendanceStatusVariant,
} from "../lib/attendance-format";

interface AttendanceDetailsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  record: AttendanceRecord | null;
  timezone: string;
}

export function AttendanceDetailsDrawer({
  open,
  onOpenChange,
  record,
  timezone,
}: AttendanceDetailsDrawerProps) {
  return (
    <Drawer open={open} onOpenChange={onOpenChange}>
      <DrawerContent className="max-w-lg overflow-y-auto">
        {record ? (
          <div className="space-y-6 pt-2">
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline">{record.employeeCode}</Badge>
                <Badge variant={getAttendanceStatusVariant(record.status)}>
                  {formatAttendanceStatusLabel(record.status)}
                </Badge>
                {record.manuallyCorrected ? (
                  <Badge variant="warning">HR Corrected</Badge>
                ) : null}
              </div>
              <h2 className="mt-3 text-xl font-bold text-foreground">
                {record.employeeName}
              </h2>
              <p className="text-sm text-muted-foreground">
                {record.departmentName ?? "Unassigned"} • {formatDate(record.attendanceDate)}
              </p>
            </div>

            <div className="grid grid-cols-2 gap-3 rounded-xl border border-border bg-secondary/40 p-4 text-sm">
              <div>
                <p className="text-xs text-muted-foreground">Check-in ({timezone})</p>
                <p className="mt-0.5 font-semibold">
                  {formatTimeInZone(record.checkInTime, timezone)}
                </p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Check-out ({timezone})</p>
                <p className="mt-0.5 font-semibold">
                  {formatTimeInZone(record.checkOutTime, timezone)}
                </p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Total working</p>
                <p className="mt-0.5 font-semibold">
                  {formatMinutesDuration(record.totalWorkingMinutes)}
                </p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Late / Early</p>
                <p className="mt-0.5 font-semibold">
                  {record.lateMinutes}m late • {record.earlyDepartureMinutes}m early
                </p>
              </div>
            </div>

            <div className="space-y-2">
              <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                Remarks
              </p>
              <p className="rounded-lg border border-border bg-card p-3 text-sm text-foreground">
                {record.remarks || "No remarks recorded."}
              </p>
            </div>

            {record.manuallyCorrected ? (
              <div className="space-y-2 rounded-xl border border-warning/40 bg-warning/10 p-4 text-sm">
                <p className="text-xs font-semibold uppercase tracking-wide text-warning">
                  Audit & correction history
                </p>
                <p className="text-foreground">
                  <span className="font-semibold">Reason:</span>{" "}
                  {record.correctionReason || "No reason logged"}
                </p>
                <p className="text-xs text-muted-foreground">
                  Updated by {record.correctedByName ?? "Authorized HR"} on{" "}
                  {formatDateTimeInZone(record.correctedAt, timezone)}
                </p>
              </div>
            ) : null}

            <div className="border-t border-border pt-4 text-xs text-muted-foreground">
              <p>Created: {formatDateTimeInZone(record.createdAt, timezone)}</p>
              <p>Last updated: {formatDateTimeInZone(record.updatedAt, timezone)}</p>
            </div>
          </div>
        ) : null}
      </DrawerContent>
    </Drawer>
  );
}
