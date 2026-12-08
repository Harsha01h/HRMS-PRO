import { useEffect, useState, type FormEvent } from "react";
import { toast } from "sonner";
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
import type { Employee, EmploymentStatus } from "@/types/employee";
import { useUpdateEmployeeStatusMutation } from "../hooks/use-employees";

interface EmployeeStatusDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  employee: Employee | null;
}

export function EmployeeStatusDialog({
  open,
  onOpenChange,
  employee,
}: EmployeeStatusDialogProps) {
  const [status, setStatus] = useState<EmploymentStatus>("ACTIVE");
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const mutation = useUpdateEmployeeStatusMutation();

  useEffect(() => {
    if (open && employee) {
      setStatus(employee.employmentStatus);
      setErrorMessage(null);
    }
  }, [employee, open]);

  if (!employee) {
    return null;
  }

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!employee) {
      return;
    }
    setErrorMessage(null);
    try {
      await mutation.mutateAsync({ id: employee.id, employmentStatus: status });
      toast.success(
        `Updated status for ${employee.firstName} ${employee.lastName} to ${status}.`,
      );
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to update employee status.");
      setErrorMessage(parsed.message);
      toast.error(parsed.message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-md">
        <DialogHeader>
          <DialogTitle>Update employment status</DialogTitle>
          <DialogDescription>
            Change status for {employee.firstName} {employee.lastName} ({employee.employeeCode}).
            Setting INACTIVE or TERMINATED suspends sign-in access.
          </DialogDescription>
        </DialogHeader>
        <form className="mt-4 space-y-4" onSubmit={handleSubmit}>
          {errorMessage ? (
            <div className="rounded-xl border border-danger/40 bg-danger/10 px-4 py-3 text-sm text-danger">
              {errorMessage}
            </div>
          ) : null}

          <div className="space-y-2">
            <Label htmlFor="employeeStatusSelect">Employment status</Label>
            <select
              className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm"
              id="employeeStatusSelect"
              onChange={(event) => setStatus(event.target.value as EmploymentStatus)}
              value={status}
            >
              <option value="ACTIVE">ACTIVE</option>
              <option value="ON_LEAVE">ON_LEAVE</option>
              <option value="INACTIVE">INACTIVE</option>
              <option value="TERMINATED">TERMINATED</option>
            </select>
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button
              disabled={mutation.isPending}
              onClick={() => onOpenChange(false)}
              type="button"
              variant="outline"
            >
              Cancel
            </Button>
            <Button disabled={mutation.isPending} type="submit">
              {mutation.isPending ? <Loader /> : "Confirm status"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
