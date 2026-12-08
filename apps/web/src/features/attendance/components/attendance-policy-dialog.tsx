import { zodResolver } from "@hookform/resolvers/zod";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { z } from "zod";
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
import type { AttendancePolicy, DayOfWeek } from "@/types/attendance";
import { useUpdateAttendancePolicyMutation } from "../hooks/use-attendance";

const DAYS_OF_WEEK: Array<{ value: DayOfWeek; label: string }> = [
  { value: "MONDAY", label: "Mon" },
  { value: "TUESDAY", label: "Tue" },
  { value: "WEDNESDAY", label: "Wed" },
  { value: "THURSDAY", label: "Thu" },
  { value: "FRIDAY", label: "Fri" },
  { value: "SATURDAY", label: "Sat" },
  { value: "SUNDAY", label: "Sun" },
];

const policySchema = z
  .object({
    timezone: z.string().trim().min(1, "Timezone is required."),
    workStartTime: z.string().min(1, "Work start time is required."),
    workEndTime: z.string().min(1, "Work end time is required."),
    gracePeriodMinutes: z.coerce.number().int().min(0).max(180),
    minFullDayMinutes: z.coerce.number().int().min(60).max(720),
    minHalfDayMinutes: z.coerce.number().int().min(30).max(480),
    weeklyOffDays: z
      .array(
        z.enum([
          "MONDAY",
          "TUESDAY",
          "WEDNESDAY",
          "THURSDAY",
          "FRIDAY",
          "SATURDAY",
          "SUNDAY",
        ]),
      )
      .min(1, "Select at least one weekly-off day."),
  })
  .refine((v) => v.workEndTime > v.workStartTime, {
    message: "Work end time must be later than start time.",
    path: ["workEndTime"],
  })
  .refine((v) => v.minFullDayMinutes >= v.minHalfDayMinutes, {
    message: "Full-day minutes must be at least half-day minutes.",
    path: ["minFullDayMinutes"],
  });

type PolicyFormValues = z.infer<typeof policySchema>;

interface AttendancePolicyDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  policy: AttendancePolicy | null;
}

export function AttendancePolicyDialog({
  open,
  onOpenChange,
  policy,
}: AttendancePolicyDialogProps) {
  const updateMutation = useUpdateAttendancePolicyMutation();
  const [submitError, setSubmitError] = useState<string | null>(null);

  const form = useForm<PolicyFormValues>({
    resolver: zodResolver(policySchema),
    defaultValues: {
      timezone: "Asia/Kolkata",
      workStartTime: "09:30",
      workEndTime: "18:30",
      gracePeriodMinutes: 15,
      minFullDayMinutes: 480,
      minHalfDayMinutes: 240,
      weeklyOffDays: ["SATURDAY", "SUNDAY"],
    },
  });

  useEffect(() => {
    if (open && policy) {
      setSubmitError(null);
      form.reset({
        timezone: policy.timezone,
        workStartTime: policy.workStartTime.slice(0, 5),
        workEndTime: policy.workEndTime.slice(0, 5),
        gracePeriodMinutes: policy.gracePeriodMinutes,
        minFullDayMinutes: policy.minFullDayMinutes,
        minHalfDayMinutes: policy.minHalfDayMinutes,
        weeklyOffDays: policy.weeklyOffDays,
      });
    }
  }, [open, policy, form]);

  const selectedWeeklyOffs = form.watch("weeklyOffDays");

  function toggleDay(day: DayOfWeek) {
    const current = new Set(selectedWeeklyOffs);
    if (current.has(day)) {
      current.delete(day);
    } else {
      current.add(day);
    }
    form.setValue("weeklyOffDays", Array.from(current), { shouldValidate: true });
  }

  async function onSubmit(values: PolicyFormValues) {
    setSubmitError(null);
    try {
      await updateMutation.mutateAsync({
        timezone: values.timezone.trim(),
        workStartTime: `${values.workStartTime.slice(0, 5)}:00`,
        workEndTime: `${values.workEndTime.slice(0, 5)}:00`,
        gracePeriodMinutes: values.gracePeriodMinutes,
        minFullDayMinutes: values.minFullDayMinutes,
        minHalfDayMinutes: values.minHalfDayMinutes,
        weeklyOffDays: values.weeklyOffDays,
      });
      toast.success("Attendance working schedule updated.");
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to update attendance schedule.");
      setSubmitError(parsed.message);
      toast.error(parsed.message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>Working Schedule & Policy</DialogTitle>
          <DialogDescription>
            Configure organization working hours, grace period, minimum working minutes, timezone, and weekly-off days.
          </DialogDescription>
        </DialogHeader>

        <form className="mt-4 space-y-4" onSubmit={form.handleSubmit(onSubmit)}>
          {submitError ? (
            <div className="rounded-lg border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
              {submitError}
            </div>
          ) : null}

          <div>
            <Label htmlFor="policy-timezone">Business timezone (IANA)</Label>
            <Input id="policy-timezone" placeholder="Asia/Kolkata" {...form.register("timezone")} />
            {form.formState.errors.timezone ? (
              <p className="mt-1 text-xs text-danger">{form.formState.errors.timezone.message}</p>
            ) : null}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label htmlFor="policy-start">Work start time</Label>
              <Input id="policy-start" type="time" {...form.register("workStartTime")} />
              {form.formState.errors.workStartTime ? (
                <p className="mt-1 text-xs text-danger">{form.formState.errors.workStartTime.message}</p>
              ) : null}
            </div>
            <div>
              <Label htmlFor="policy-end">Work end time</Label>
              <Input id="policy-end" type="time" {...form.register("workEndTime")} />
              {form.formState.errors.workEndTime ? (
                <p className="mt-1 text-xs text-danger">{form.formState.errors.workEndTime.message}</p>
              ) : null}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3">
            <div>
              <Label htmlFor="policy-grace">Grace (min)</Label>
              <Input id="policy-grace" type="number" {...form.register("gracePeriodMinutes")} />
            </div>
            <div>
              <Label htmlFor="policy-full">Full-day (min)</Label>
              <Input id="policy-full" type="number" {...form.register("minFullDayMinutes")} />
              {form.formState.errors.minFullDayMinutes ? (
                <p className="mt-1 text-xs text-danger">
                  {form.formState.errors.minFullDayMinutes.message}
                </p>
              ) : null}
            </div>
            <div>
              <Label htmlFor="policy-half">Half-day (min)</Label>
              <Input id="policy-half" type="number" {...form.register("minHalfDayMinutes")} />
            </div>
          </div>

          <div>
            <Label>Weekly-off days</Label>
            <div className="mt-2 flex flex-wrap gap-2">
              {DAYS_OF_WEEK.map((day) => {
                const active = selectedWeeklyOffs.includes(day.value);
                return (
                  <button
                    key={day.value}
                    type="button"
                    onClick={() => toggleDay(day.value)}
                    className={`rounded-lg border px-3 py-1.5 text-xs font-semibold transition ${
                      active
                        ? "border-primary bg-primary text-primary-foreground"
                        : "border-border bg-card text-muted-foreground hover:text-foreground"
                    }`}
                  >
                    {day.label}
                  </button>
                );
              })}
            </div>
            {form.formState.errors.weeklyOffDays ? (
              <p className="mt-1 text-xs text-danger">
                {form.formState.errors.weeklyOffDays.message}
              </p>
            ) : null}
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button disabled={updateMutation.isPending} type="submit">
              {updateMutation.isPending ? <Loader className="mr-2 h-4 w-4" /> : null}
              Save schedule
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
