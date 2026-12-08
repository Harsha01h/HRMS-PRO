import { zodResolver } from "@hookform/resolvers/zod";
import { useEffect, useMemo, useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { z } from "zod";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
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
import type { HalfDaySession, LeaveBalance, LeaveType } from "@/types/leave";
import { useApplyLeaveMutation } from "../hooks/use-leave";
import {
  calculateInclusiveCalendarDays,
  formatDaysCount,
} from "../lib/leave-format";

const applyLeaveSchema = z
  .object({
    leaveTypeId: z.string().min(1, "Select a leave type."),
    startDate: z.string().min(1, "Start date is required."),
    endDate: z.string().min(1, "End date is required."),
    halfDay: z.boolean(),
    halfDaySession: z.enum(["FIRST_HALF", "SECOND_HALF"]).optional(),
    reason: z
      .string()
      .trim()
      .min(3, "Reason must be at least 3 characters.")
      .max(1000, "Reason must not exceed 1000 characters."),
  })
  .refine((vals) => vals.endDate >= vals.startDate, {
    message: "End date must not be earlier than start date.",
    path: ["endDate"],
  })
  .refine((vals) => !vals.halfDay || vals.startDate === vals.endDate, {
    message: "Half-day leave requires a single date (start and end date must match).",
    path: ["endDate"],
  });

type ApplyLeaveFormValues = z.infer<typeof applyLeaveSchema>;

interface ApplyLeaveDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  leaveTypes: LeaveType[];
  balances: LeaveBalance[];
}

export function ApplyLeaveDialog({
  open,
  onOpenChange,
  leaveTypes,
  balances,
}: ApplyLeaveDialogProps) {
  const applyMutation = useApplyLeaveMutation();
  const [submitError, setSubmitError] = useState<string | null>(null);

  const defaultDate = new Date().toISOString().slice(0, 10);

  const form = useForm<ApplyLeaveFormValues>({
    resolver: zodResolver(applyLeaveSchema),
    defaultValues: {
      leaveTypeId: leaveTypes[0]?.id ?? "",
      startDate: defaultDate,
      endDate: defaultDate,
      halfDay: false,
      halfDaySession: "FIRST_HALF",
      reason: "",
    },
  });

  useEffect(() => {
    if (open) {
      setSubmitError(null);
      form.reset({
        leaveTypeId: leaveTypes[0]?.id ?? "",
        startDate: defaultDate,
        endDate: defaultDate,
        halfDay: false,
        halfDaySession: "FIRST_HALF",
        reason: "",
      });
    }
  }, [open, leaveTypes, defaultDate, form]);

  const watchTypeId = form.watch("leaveTypeId");
  const watchStart = form.watch("startDate");
  const watchEnd = form.watch("endDate");
  const watchHalfDay = form.watch("halfDay");

  const selectedType = useMemo(
    () => leaveTypes.find((t) => t.id === watchTypeId) ?? null,
    [leaveTypes, watchTypeId],
  );

  const selectedBalance = useMemo(
    () => balances.find((b) => b.leaveTypeId === watchTypeId) ?? null,
    [balances, watchTypeId],
  );

  const canUseHalfDay =
    Boolean(selectedType?.halfDayAllowed) && Boolean(watchStart) && watchStart === watchEnd;

  useEffect(() => {
    if (!canUseHalfDay && watchHalfDay) {
      form.setValue("halfDay", false);
    }
  }, [canUseHalfDay, watchHalfDay, form]);

  const calculatedDays = useMemo(() => {
    if (watchHalfDay && canUseHalfDay) {
      return 0.5;
    }
    return calculateInclusiveCalendarDays(watchStart, watchEnd);
  }, [watchHalfDay, canUseHalfDay, watchStart, watchEnd]);

  async function onSubmit(values: ApplyLeaveFormValues) {
    setSubmitError(null);
    try {
      await applyMutation.mutateAsync({
        leaveTypeId: values.leaveTypeId,
        startDate: values.startDate,
        endDate: values.endDate,
        halfDay: values.halfDay && canUseHalfDay,
        halfDaySession:
          values.halfDay && canUseHalfDay
            ? ((values.halfDaySession ?? "FIRST_HALF") as HalfDaySession)
            : null,
        reason: values.reason.trim(),
      });
      toast.success("Leave request submitted successfully.");
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to submit leave request.");
      setSubmitError(parsed.message);
      toast.error(parsed.message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Apply for leave</DialogTitle>
          <DialogDescription>
            Submit a new time-off request. Balances are verified before submission and deducted upon approval.
          </DialogDescription>
        </DialogHeader>

        <form className="mt-4 space-y-4" onSubmit={form.handleSubmit(onSubmit)}>
          {submitError ? (
            <div className="rounded-lg border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
              {submitError}
            </div>
          ) : null}

          <div>
            <Label htmlFor="leave-type-select">Leave type</Label>
            <select
              id="leave-type-select"
              className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
              {...form.register("leaveTypeId")}
            >
              <option value="">Select leave type...</option>
              {leaveTypes.map((type) => (
                <option key={type.id} value={type.id}>
                  {type.name} ({type.code}){type.paid ? "" : " - Unpaid"}
                </option>
              ))}
            </select>
            {form.formState.errors.leaveTypeId ? (
              <p className="mt-1 text-xs text-danger">
                {form.formState.errors.leaveTypeId.message}
              </p>
            ) : null}
          </div>

          {selectedType ? (
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-border bg-secondary/40 px-4 py-3 text-xs">
              <div>
                <span className="text-muted-foreground">Available balance: </span>
                <span className="font-semibold text-foreground">
                  {selectedBalance
                    ? formatDaysCount(selectedBalance.availableDays)
                    : formatDaysCount(selectedType.defaultAnnualAllowance)}
                </span>
              </div>
              {selectedType.maximumConsecutiveDays ? (
                <Badge variant="outline">
                  Max {selectedType.maximumConsecutiveDays} consecutive days
                </Badge>
              ) : null}
            </div>
          ) : null}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label htmlFor="leave-start">Start date</Label>
              <Input id="leave-start" type="date" {...form.register("startDate")} />
              {form.formState.errors.startDate ? (
                <p className="mt-1 text-xs text-danger">
                  {form.formState.errors.startDate.message}
                </p>
              ) : null}
            </div>
            <div>
              <Label htmlFor="leave-end">End date</Label>
              <Input id="leave-end" type="date" {...form.register("endDate")} />
              {form.formState.errors.endDate ? (
                <p className="mt-1 text-xs text-danger">
                  {form.formState.errors.endDate.message}
                </p>
              ) : null}
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border px-4 py-3">
            <label className="flex items-center gap-2 text-sm text-foreground">
              <input
                checked={watchHalfDay}
                disabled={!canUseHalfDay}
                type="checkbox"
                onChange={(event) => form.setValue("halfDay", event.target.checked)}
              />
              <span>Half-day leave (0.5 day)</span>
            </label>

            {watchHalfDay && canUseHalfDay ? (
              <select
                aria-label="Half-day session"
                className="h-9 rounded-lg border border-input bg-card px-2.5 text-xs text-foreground outline-none"
                {...form.register("halfDaySession")}
              >
                <option value="FIRST_HALF">First Half</option>
                <option value="SECOND_HALF">Second Half</option>
              </select>
            ) : null}

            <Badge variant="outline">
              Calculated duration: {formatDaysCount(calculatedDays)}
            </Badge>
          </div>

          <div>
            <Label htmlFor="leave-reason">
              Reason <span className="text-danger">*</span>
            </Label>
            <textarea
              id="leave-reason"
              rows={3}
              placeholder="Provide a concise reason for your leave request..."
              className="flex w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
              {...form.register("reason")}
            />
            {form.formState.errors.reason ? (
              <p className="mt-1 text-xs text-danger">
                {form.formState.errors.reason.message}
              </p>
            ) : null}
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button disabled={applyMutation.isPending} type="submit">
              {applyMutation.isPending ? <Loader className="mr-2 h-4 w-4" /> : null}
              Submit request
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
