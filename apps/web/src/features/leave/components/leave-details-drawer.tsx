import { Badge } from "@/components/ui/badge";
import { Drawer, DrawerContent } from "@/components/ui/drawer";
import { formatDate } from "@/lib/utils";
import type { LeaveRequestItem } from "@/types/leave";
import { formatDaysCount, getLeaveStatusVariant } from "../lib/leave-format";

interface LeaveDetailsDrawerProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  request: LeaveRequestItem | null;
}

export function LeaveDetailsDrawer({
  open,
  onOpenChange,
  request,
}: LeaveDetailsDrawerProps) {
  return (
    <Drawer open={open} onOpenChange={onOpenChange}>
      <DrawerContent className="max-w-lg overflow-y-auto">
        {request ? (
          <div className="space-y-6 pt-2">
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline">{request.employeeCode}</Badge>
                <Badge variant="outline">{request.leaveTypeCode}</Badge>
                <Badge variant={getLeaveStatusVariant(request.status)}>{request.status}</Badge>
              </div>
              <h2 className="mt-3 text-xl font-bold text-foreground">
                {request.employeeName}
              </h2>
              <p className="text-sm text-muted-foreground">
                {request.departmentName ?? "Unassigned"} • {request.leaveTypeName}
              </p>
            </div>

            <div className="grid grid-cols-2 gap-3 rounded-xl border border-border bg-secondary/40 p-4 text-sm">
              <div>
                <p className="text-xs text-muted-foreground">Start date</p>
                <p className="mt-0.5 font-semibold">{formatDate(request.startDate)}</p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">End date</p>
                <p className="mt-0.5 font-semibold">{formatDate(request.endDate)}</p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Duration</p>
                <p className="mt-0.5 font-semibold">
                  {formatDaysCount(request.totalDays)}
                  {request.halfDay && request.halfDaySession
                    ? ` (${request.halfDaySession.replace("_", " ")})`
                    : ""}
                </p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Applied on</p>
                <p className="mt-0.5 font-semibold">{formatDate(request.createdAt)}</p>
              </div>
            </div>

            <div className="space-y-2">
              <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                Employee reason
              </p>
              <p className="rounded-lg border border-border bg-card p-3 text-sm text-foreground">
                {request.reason}
              </p>
            </div>

            {request.reviewedByName ? (
              <div className="space-y-2 rounded-xl border border-border bg-secondary/30 p-4 text-sm">
                <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                  Review decision
                </p>
                <p className="font-medium text-foreground">
                  Reviewed by {request.reviewedByName}
                  {request.reviewedAt ? ` on ${formatDate(request.reviewedAt)}` : ""}
                </p>
                {request.reviewerComments ? (
                  <p className="text-muted-foreground">
                    Comments: <span className="text-foreground">{request.reviewerComments}</span>
                  </p>
                ) : null}
              </div>
            ) : null}

            {request.status === "CANCELLED" ? (
              <div className="space-y-1 rounded-xl border border-border bg-secondary/30 p-4 text-sm">
                <p className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                  Cancellation details
                </p>
                <p className="text-foreground">
                  Cancelled{request.cancelledAt ? ` on ${formatDate(request.cancelledAt)}` : ""}
                </p>
                {request.cancellationReason ? (
                  <p className="text-muted-foreground">Reason: {request.cancellationReason}</p>
                ) : null}
              </div>
            ) : null}
          </div>
        ) : null}
      </DrawerContent>
    </Drawer>
  );
}
