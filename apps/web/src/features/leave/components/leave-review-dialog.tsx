import { useEffect, useState } from "react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type { LeaveRequestItem } from "@/types/leave";
import {
  useApproveLeaveMutation,
  useRejectLeaveMutation,
} from "../hooks/use-leave";
import { formatDaysCount } from "../lib/leave-format";

interface LeaveReviewDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  request: LeaveRequestItem | null;
  mode: "approve" | "reject";
}

export function LeaveReviewDialog({
  open,
  onOpenChange,
  request,
  mode,
}: LeaveReviewDialogProps) {
  const approveMutation = useApproveLeaveMutation();
  const rejectMutation = useRejectLeaveMutation();
  const [comments, setComments] = useState("");
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    if (open) {
      setComments("");
      setErrorMsg(null);
    }
  }, [open, request]);

  const isPending = approveMutation.isPending || rejectMutation.isPending;

  async function handleSubmit(event: React.FormEvent) {
    event.preventDefault();
    if (!request) {
      return;
    }
    setErrorMsg(null);

    if (mode === "reject" && comments.trim().length < 3) {
      setErrorMsg("A rejection reason of at least 3 characters is required.");
      return;
    }

    try {
      if (mode === "approve") {
        await approveMutation.mutateAsync({ id: request.id, comments });
        toast.success(`Approved leave request for ${request.employeeName}.`);
      } else {
        await rejectMutation.mutateAsync({ id: request.id, comments });
        toast.success(`Rejected leave request for ${request.employeeName}.`);
      }
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to process review action.");
      setErrorMsg(parsed.message);
      toast.error(parsed.message);
    }
  }

  if (!request) {
    return null;
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>
            {mode === "approve" ? "Approve leave request" : "Reject leave request"}
          </DialogTitle>
          <DialogDescription>
            {mode === "approve"
              ? "Approving deducts days from the employee balance and syncs ON_LEAVE attendance."
              : "Provide a clear reason explaining why this leave request cannot be approved."}
          </DialogDescription>
        </DialogHeader>

        <div className="mt-4 rounded-xl border border-border bg-secondary/40 p-4 text-sm">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <span className="font-semibold text-foreground">
              {request.employeeName} ({request.employeeCode})
            </span>
            <Badge variant="outline">{request.leaveTypeName}</Badge>
          </div>
          <p className="mt-1 text-xs text-muted-foreground">
            {formatDate(request.startDate)} – {formatDate(request.endDate)} •{" "}
            {formatDaysCount(request.totalDays)}
          </p>
          <p className="mt-2 text-xs text-foreground">
            <span className="text-muted-foreground">Reason: </span>
            {request.reason}
          </p>
        </div>

        <form className="mt-4 space-y-4" onSubmit={handleSubmit}>
          {errorMsg ? (
            <div className="rounded-lg border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
              {errorMsg}
            </div>
          ) : null}

          <div>
            <Label htmlFor="review-comments">
              {mode === "reject" ? "Rejection reason *" : "Reviewer comments (optional)"}
            </Label>
            <textarea
              id="review-comments"
              rows={3}
              placeholder={
                mode === "reject"
                  ? "Explain why this request is rejected..."
                  : "Optional approval note..."
              }
              className="flex w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
              value={comments}
              onChange={(event) => setComments(event.target.value)}
            />
          </div>

          <div className="flex justify-end gap-3">
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button
              disabled={isPending}
              type="submit"
              variant={mode === "reject" ? "danger" : "primary"}
            >
              {isPending ? <Loader className="mr-2 h-4 w-4" /> : null}
              {mode === "approve" ? "Confirm approval" : "Confirm rejection"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
