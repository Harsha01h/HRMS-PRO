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
import type { LeaveBalance } from "@/types/leave";
import { useAdjustLeaveBalanceMutation } from "../hooks/use-leave";

const adjustSchema = z
  .object({
    allocatedDays: z.coerce.number().min(0).max(365),
    usedDays: z.coerce.number().min(0).max(365),
    reason: z
      .string()
      .trim()
      .min(3, "Audit reason is required (at least 3 characters).")
      .max(500),
  })
  .refine((v) => v.usedDays <= v.allocatedDays, {
    message: "Used days cannot exceed allocated days.",
    path: ["usedDays"],
  });

type AdjustFormValues = z.infer<typeof adjustSchema>;

interface AdjustBalanceDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  balance: LeaveBalance | null;
}

export function AdjustBalanceDialog({
  open,
  onOpenChange,
  balance,
}: AdjustBalanceDialogProps) {
  const adjustMutation = useAdjustLeaveBalanceMutation();
  const [submitError, setSubmitError] = useState<string | null>(null);

  const form = useForm<AdjustFormValues>({
    resolver: zodResolver(adjustSchema),
    defaultValues: {
      allocatedDays: 0,
      usedDays: 0,
      reason: "",
    },
  });

  useEffect(() => {
    if (open && balance) {
      setSubmitError(null);
      form.reset({
        allocatedDays: balance.allocatedDays,
        usedDays: balance.usedDays,
        reason: "",
      });
    }
  }, [open, balance, form]);

  async function onSubmit(values: AdjustFormValues) {
    if (!balance) {
      return;
    }
    setSubmitError(null);
    try {
      await adjustMutation.mutateAsync({
        id: balance.id,
        payload: {
          allocatedDays: Number(values.allocatedDays),
          usedDays: Number(values.usedDays),
          reason: values.reason.trim(),
        },
      });
      toast.success(
        `Adjusted ${balance.leaveTypeCode} balance for ${balance.employeeName} (${balance.year}).`,
      );
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to adjust leave balance.");
      setSubmitError(parsed.message);
      toast.error(parsed.message);
    }
  }

  if (!balance) {
    return null;
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Adjust leave balance</DialogTitle>
          <DialogDescription>
            Audited update for <span className="font-semibold text-foreground">{balance.employeeName}</span>{" "}
            • {balance.leaveTypeName} ({balance.year}).
          </DialogDescription>
        </DialogHeader>

        <div className="mt-3 grid grid-cols-3 gap-2 rounded-xl border border-border bg-secondary/40 p-3 text-center text-xs">
          <div>
            <p className="text-muted-foreground">Allocated</p>
            <p className="font-bold text-foreground">{balance.allocatedDays}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Used</p>
            <p className="font-bold text-foreground">{balance.usedDays}</p>
          </div>
          <div>
            <p className="text-muted-foreground">Pending</p>
            <p className="font-bold text-warning">{balance.pendingDays}</p>
          </div>
        </div>

        <form className="mt-4 space-y-4" onSubmit={form.handleSubmit(onSubmit)}>
          {submitError ? (
            <div className="rounded-lg border border-danger/30 bg-danger/10 px-3 py-2 text-sm text-danger">
              {submitError}
            </div>
          ) : null}

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <Label htmlFor="bal-alloc">Allocated days</Label>
              <Input id="bal-alloc" step="0.5" type="number" {...form.register("allocatedDays")} />
            </div>
            <div>
              <Label htmlFor="bal-used">Used days</Label>
              <Input id="bal-used" step="0.5" type="number" {...form.register("usedDays")} />
              {form.formState.errors.usedDays ? (
                <p className="mt-1 text-xs text-danger">
                  {form.formState.errors.usedDays.message}
                </p>
              ) : null}
            </div>
          </div>

          <div>
            <Label htmlFor="bal-reason">Audit reason *</Label>
            <textarea
              id="bal-reason"
              rows={3}
              placeholder="Explain why this balance is being adjusted..."
              className="flex w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
              {...form.register("reason")}
            />
            {form.formState.errors.reason ? (
              <p className="mt-1 text-xs text-danger">{form.formState.errors.reason.message}</p>
            ) : null}
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button type="button" variant="outline" onClick={() => onOpenChange(false)}>
              Cancel
            </Button>
            <Button disabled={adjustMutation.isPending} type="submit">
              {adjustMutation.isPending ? <Loader className="mr-2 h-4 w-4" /> : null}
              Save adjustment
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
