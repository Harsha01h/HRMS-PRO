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
import type { LeaveType } from "@/types/leave";
import {
  useCreateLeaveTypeMutation,
  useUpdateLeaveTypeMutation,
} from "../hooks/use-leave";

const leaveTypeSchema = z.object({
  name: z.string().trim().min(2, "Name must be at least 2 characters.").max(80),
  code: z
    .string()
    .trim()
    .min(2, "Code must be at least 2 characters.")
    .max(32)
    .regex(/^[A-Za-z0-9_-]+$/, "Use only letters, numbers, hyphens, and underscores."),
  description: z.string().trim().max(500).optional(),
  defaultAnnualAllowance: z.coerce.number().min(0).max(365),
  maximumConsecutiveDays: z.string().optional(),
  paid: z.boolean(),
  halfDayAllowed: z.boolean(),
  active: z.boolean(),
});

type LeaveTypeFormValues = z.infer<typeof leaveTypeSchema>;

interface LeaveTypeDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  leaveType: LeaveType | null;
}

export function LeaveTypeDialog({
  open,
  onOpenChange,
  leaveType,
}: LeaveTypeDialogProps) {
  const createMutation = useCreateLeaveTypeMutation();
  const updateMutation = useUpdateLeaveTypeMutation();
  const [submitError, setSubmitError] = useState<string | null>(null);

  const form = useForm<LeaveTypeFormValues>({
    resolver: zodResolver(leaveTypeSchema),
    defaultValues: {
      name: "",
      code: "",
      description: "",
      defaultAnnualAllowance: 12,
      maximumConsecutiveDays: "",
      paid: true,
      halfDayAllowed: true,
      active: true,
    },
  });

  useEffect(() => {
    if (open) {
      setSubmitError(null);
      if (leaveType) {
        form.reset({
          name: leaveType.name,
          code: leaveType.code,
          description: leaveType.description ?? "",
          defaultAnnualAllowance: leaveType.defaultAnnualAllowance,
          maximumConsecutiveDays: leaveType.maximumConsecutiveDays
            ? String(leaveType.maximumConsecutiveDays)
            : "",
          paid: leaveType.paid,
          halfDayAllowed: leaveType.halfDayAllowed,
          active: leaveType.active,
        });
      } else {
        form.reset({
          name: "",
          code: "",
          description: "",
          defaultAnnualAllowance: 12,
          maximumConsecutiveDays: "",
          paid: true,
          halfDayAllowed: true,
          active: true,
        });
      }
    }
  }, [open, leaveType, form]);

  const isPending = createMutation.isPending || updateMutation.isPending;

  async function onSubmit(values: LeaveTypeFormValues) {
    setSubmitError(null);
    const maxDaysRaw = values.maximumConsecutiveDays?.trim();
    const maxDays = maxDaysRaw ? Number(maxDaysRaw) : null;
    if (maxDays !== null && (Number.isNaN(maxDays) || maxDays < 1 || maxDays > 365)) {
      form.setError("maximumConsecutiveDays", {
        message: "Must be between 1 and 365 days.",
      });
      return;
    }

    const payload = {
      name: values.name.trim(),
      code: values.code.trim().toUpperCase(),
      description: values.description?.trim() || undefined,
      defaultAnnualAllowance: Number(values.defaultAnnualAllowance),
      maximumConsecutiveDays: maxDays,
      paid: values.paid,
      halfDayAllowed: values.halfDayAllowed,
      active: values.active,
    };

    try {
      if (leaveType) {
        await updateMutation.mutateAsync({ id: leaveType.id, payload });
        toast.success(`Updated leave type "${payload.name}".`);
      } else {
        await createMutation.mutateAsync(payload);
        toast.success(`Created leave type "${payload.name}".`);
      }
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to save leave type.");
      setSubmitError(parsed.message);
      toast.error(parsed.message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-lg">
        <DialogHeader>
          <DialogTitle>{leaveType ? "Edit leave type" : "Create leave type"}</DialogTitle>
          <DialogDescription>
            Configure allowance policies, half-day eligibility, and active availability.
          </DialogDescription>
        </DialogHeader>

        <form className="mt-4 space-y-4" onSubmit={form.handleSubmit(onSubmit)}>
          {submitError ? (
            <div className="rounded-lg border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
              {submitError}
            </div>
          ) : null}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label htmlFor="lt-name">Name</Label>
              <Input id="lt-name" placeholder="Wellness Leave" {...form.register("name")} />
              {form.formState.errors.name ? (
                <p className="mt-1 text-xs text-danger">{form.formState.errors.name.message}</p>
              ) : null}
            </div>
            <div>
              <Label htmlFor="lt-code">Code</Label>
              <Input id="lt-code" placeholder="WELLNESS" {...form.register("code")} />
              {form.formState.errors.code ? (
                <p className="mt-1 text-xs text-danger">{form.formState.errors.code.message}</p>
              ) : null}
            </div>
          </div>

          <div>
            <Label htmlFor="lt-desc">Description</Label>
            <Input
              id="lt-desc"
              placeholder="Policy description..."
              {...form.register("description")}
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label htmlFor="lt-allowance">Annual allowance (days)</Label>
              <Input
                id="lt-allowance"
                step="0.5"
                type="number"
                {...form.register("defaultAnnualAllowance")}
              />
            </div>
            <div>
              <Label htmlFor="lt-max">Max consecutive days (optional)</Label>
              <Input
                id="lt-max"
                placeholder="No cap"
                type="number"
                {...form.register("maximumConsecutiveDays")}
              />
              {form.formState.errors.maximumConsecutiveDays ? (
                <p className="mt-1 text-xs text-danger">
                  {form.formState.errors.maximumConsecutiveDays.message}
                </p>
              ) : null}
            </div>
          </div>

          <div className="flex flex-wrap gap-5 rounded-xl border border-border p-3 text-sm">
            <label className="flex items-center gap-2">
              <input type="checkbox" {...form.register("paid")} />
              <span>Paid leave</span>
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" {...form.register("halfDayAllowed")} />
              <span>Half-day allowed</span>
            </label>
            <label className="flex items-center gap-2">
              <input type="checkbox" {...form.register("active")} />
              <span>Active</span>
            </label>
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button disabled={isPending} type="submit">
              {isPending ? <Loader className="mr-2 h-4 w-4" /> : null}
              {leaveType ? "Save changes" : "Create leave type"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
