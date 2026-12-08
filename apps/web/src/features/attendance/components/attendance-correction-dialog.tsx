import { zodResolver } from "@hookform/resolvers/zod";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { z } from "zod";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ConfirmationDialog } from "@/components/ui/confirmation-dialog";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type { AttendanceRecord, AttendanceStatus } from "@/types/attendance";
import { useCorrectAttendanceMutation } from "../hooks/use-attendance";
import {
  ATTENDANCE_STATUS_OPTIONS,
  buildOffsetTimestampForDateAndTime,
  extractTimeInputValue,
  formatAttendanceStatusLabel,
  formatMinutesDuration,
  formatTimeInZone,
  getAttendanceStatusVariant,
} from "../lib/attendance-format";

const correctionSchema = z
  .object({
    checkInTime: z.string().optional().or(z.literal("")),
    checkOutTime: z.string().optional().or(z.literal("")),
    status: z.enum([
      "PRESENT",
      "ABSENT",
      "LATE",
      "HALF_DAY",
      "ON_LEAVE",
      "HOLIDAY",
      "WEEKLY_OFF",
    ]),
    reason: z
      .string()
      .trim()
      .min(3, "Correction reason is required (at least 3 characters).")
      .max(500, "Correction reason must not exceed 500 characters."),
    remarks: z.string().trim().max(500, "Remarks must not exceed 500 characters.").optional(),
  })
  .refine(
    (vals) => !(vals.checkOutTime && !vals.checkInTime),
    {
      message: "Check-in time is required when check-out time is provided.",
      path: ["checkInTime"],
    },
  )
  .refine(
    (vals) => {
      if (vals.checkInTime && vals.checkOutTime) {
        return vals.checkOutTime > vals.checkInTime;
      }
      return true;
    },
    {
      message: "Check-out time must be later than check-in time.",
      path: ["checkOutTime"],
    },
  );

type CorrectionFormValues = z.infer<typeof correctionSchema>;

interface AttendanceCorrectionDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  record: AttendanceRecord | null;
  timezone: string;
}

export function AttendanceCorrectionDialog({
  open,
  onOpenChange,
  record,
  timezone,
}: AttendanceCorrectionDialogProps) {
  const correctMutation = useCorrectAttendanceMutation();
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [pendingValues, setPendingValues] = useState<CorrectionFormValues | null>(null);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const form = useForm<CorrectionFormValues>({
    resolver: zodResolver(correctionSchema),
    defaultValues: {
      checkInTime: "",
      checkOutTime: "",
      status: "PRESENT",
      reason: "",
      remarks: "",
    },
  });

  useEffect(() => {
    if (open && record) {
      setSubmitError(null);
      setPendingValues(null);
      setConfirmOpen(false);
      form.reset({
        checkInTime: extractTimeInputValue(record.checkInTime, timezone),
        checkOutTime: extractTimeInputValue(record.checkOutTime, timezone),
        status: record.status,
        reason: "",
        remarks: record.remarks ?? "",
      });
    }
  }, [open, record, timezone, form]);

  function handleReviewSubmit(values: CorrectionFormValues) {
    setSubmitError(null);
    setPendingValues(values);
    setConfirmOpen(true);
  }

  async function handleConfirmSave() {
    if (!record || !pendingValues) {
      return;
    }

    const checkInIso = pendingValues.checkInTime
      ? buildOffsetTimestampForDateAndTime(record.attendanceDate, pendingValues.checkInTime, timezone)
      : null;
    const checkOutIso = pendingValues.checkOutTime
      ? buildOffsetTimestampForDateAndTime(record.attendanceDate, pendingValues.checkOutTime, timezone)
      : null;

    try {
      await correctMutation.mutateAsync({
        id: record.id,
        payload: {
          checkInTime: checkInIso,
          checkOutTime: checkOutIso,
          status: pendingValues.status as AttendanceStatus,
          reason: pendingValues.reason.trim(),
          remarks: pendingValues.remarks?.trim() || null,
        },
      });
      toast.success(`Updated attendance for ${record.employeeName} (${formatDate(record.attendanceDate)}).`);
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to save attendance correction.");
      setSubmitError(parsed.message);
      Object.entries(parsed.fieldErrors).forEach(([field, msg]) => {
        if (field in pendingValues) {
          form.setError(field as keyof CorrectionFormValues, { message: msg });
        }
      });
      toast.error(parsed.message);
    }
  }

  if (!record) {
    return null;
  }

  return (
    <>
      <Dialog open={open} onOpenChange={onOpenChange}>
        <DialogContent className="max-h-[90vh] overflow-y-auto sm:max-w-xl">
          <DialogHeader>
            <DialogTitle>Correct Attendance Record</DialogTitle>
            <DialogDescription>
              Review existing attendance details before saving an audited correction for{" "}
              <span className="font-semibold text-foreground">{record.employeeName}</span> ({record.employeeCode}).
            </DialogDescription>
          </DialogHeader>

          <div className="mt-4 rounded-xl border border-border bg-secondary/40 p-4 text-sm">
            <div className="mb-2 flex items-center justify-between gap-2">
              <span className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                Existing values ({formatDate(record.attendanceDate)})
              </span>
              <Badge variant={getAttendanceStatusVariant(record.status)}>
                {formatAttendanceStatusLabel(record.status)}
              </Badge>
            </div>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              <div>
                <p className="text-xs text-muted-foreground">Check-in</p>
                <p className="font-medium">{formatTimeInZone(record.checkInTime, timezone)}</p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Check-out</p>
                <p className="font-medium">{formatTimeInZone(record.checkOutTime, timezone)}</p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Worked</p>
                <p className="font-medium">{formatMinutesDuration(record.totalWorkingMinutes)}</p>
              </div>
              <div>
                <p className="text-xs text-muted-foreground">Department</p>
                <p className="font-medium">{record.departmentName ?? "Unassigned"}</p>
              </div>
            </div>
            {record.remarks ? (
              <p className="mt-2 text-xs text-muted-foreground">
                Current remarks: <span className="text-foreground">{record.remarks}</span>
              </p>
            ) : null}
          </div>

          <form className="mt-5 space-y-4" onSubmit={form.handleSubmit(handleReviewSubmit)}>
            {submitError ? (
              <div className="rounded-lg border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
                {submitError}
              </div>
            ) : null}

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <Label htmlFor="corr-check-in">Check-in time ({timezone})</Label>
                <Input
                  id="corr-check-in"
                  type="time"
                  {...form.register("checkInTime")}
                />
                {form.formState.errors.checkInTime ? (
                  <p className="mt-1 text-xs text-danger">
                    {form.formState.errors.checkInTime.message}
                  </p>
                ) : null}
              </div>
              <div>
                <Label htmlFor="corr-check-out">Check-out time ({timezone})</Label>
                <Input
                  id="corr-check-out"
                  type="time"
                  {...form.register("checkOutTime")}
                />
                {form.formState.errors.checkOutTime ? (
                  <p className="mt-1 text-xs text-danger">
                    {form.formState.errors.checkOutTime.message}
                  </p>
                ) : null}
              </div>
            </div>

            <div>
              <Label htmlFor="corr-status">Attendance status</Label>
              <select
                id="corr-status"
                className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
                {...form.register("status")}
              >
                {ATTENDANCE_STATUS_OPTIONS.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <Label htmlFor="corr-reason">
                Correction reason <span className="text-danger">*</span>
              </Label>
              <textarea
                id="corr-reason"
                rows={3}
                placeholder="Explain why this attendance record is being adjusted..."
                className="flex w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
                {...form.register("reason")}
              />
              {form.formState.errors.reason ? (
                <p className="mt-1 text-xs text-danger">
                  {form.formState.errors.reason.message}
                </p>
              ) : null}
            </div>

            <div>
              <Label htmlFor="corr-remarks">Remarks (optional)</Label>
              <Input
                id="corr-remarks"
                placeholder="Optional note visible on attendance log"
                {...form.register("remarks")}
              />
              {form.formState.errors.remarks ? (
                <p className="mt-1 text-xs text-danger">
                  {form.formState.errors.remarks.message}
                </p>
              ) : null}
            </div>

            <div className="flex justify-end gap-3 pt-2">
              <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
                Cancel
              </Button>
              <Button disabled={correctMutation.isPending} type="submit">
                {correctMutation.isPending ? <Loader className="mr-2 h-4 w-4" /> : null}
                Save correction
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>

      <ConfirmationDialog
        cancelLabel="Back"
        confirmLabel="Confirm correction"
        description={
          pendingValues
            ? `Confirm updating ${record.employeeName}'s attendance for ${formatDate(record.attendanceDate)} to ${formatAttendanceStatusLabel(pendingValues.status)} with reason: "${pendingValues.reason.trim()}"`
            : "Confirm saving attendance correction?"
        }
        open={confirmOpen}
        onConfirm={handleConfirmSave}
        onOpenChange={setConfirmOpen}
        title="Confirm attendance correction"
      />
    </>
  );
}
