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
import { useUsersQuery } from "@/features/users/hooks/use-users-query";
import type { Department } from "@/types/department";
import { useUpdateDepartmentHeadMutation } from "../hooks/use-departments";
import { extractApiError } from "../lib/api-error";

interface DepartmentHeadDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  department: Department | null;
}

export function DepartmentHeadDialog({
  open,
  onOpenChange,
  department,
}: DepartmentHeadDialogProps) {
  const [selectedHeadId, setSelectedHeadId] = useState("");
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const usersQuery = useUsersQuery({ enabled: open && Boolean(department) });
  const mutation = useUpdateDepartmentHeadMutation();

  useEffect(() => {
    if (open && department) {
      setSelectedHeadId(department.departmentHead?.id ?? "");
      setErrorMessage(null);
    }
  }, [department, open]);

  if (!department) {
    return null;
  }

  const eligibleHeads = (usersQuery.data ?? []).filter(
    (user) =>
      user.status === "ACTIVE" &&
      user.department.toLowerCase() === department.departmentName.toLowerCase(),
  );

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!department) {
      return;
    }
    setErrorMessage(null);
    try {
      await mutation.mutateAsync({
        id: department.id,
        departmentHeadId: selectedHeadId || null,
      });
      toast.success(
        selectedHeadId
          ? `Updated department head for "${department.departmentName}".`
          : `Cleared department head for "${department.departmentName}".`,
      );
      onOpenChange(false);
    } catch (error) {
      const parsed = extractApiError(error, "Failed to update department head.");
      setErrorMessage(parsed.message);
      toast.error(parsed.message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-md">
        <DialogHeader>
          <DialogTitle>Assign department head</DialogTitle>
          <DialogDescription>
            Choose an active employee belonging to {department.departmentName} (
            {department.departmentCode}) or clear the assignment.
          </DialogDescription>
        </DialogHeader>
        <form className="mt-4 space-y-4" onSubmit={handleSubmit}>
          {errorMessage ? (
            <div className="rounded-xl border border-danger/40 bg-danger/10 px-4 py-3 text-sm text-danger">
              {errorMessage}
            </div>
          ) : null}

          <div className="space-y-2">
            <Label htmlFor="assignHeadSelect">Department head</Label>
            <select
              className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm shadow-sm transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:opacity-50"
              disabled={usersQuery.isLoading}
              id="assignHeadSelect"
              onChange={(event) => setSelectedHeadId(event.target.value)}
              value={selectedHeadId}
            >
              <option value="">Unassigned</option>
              {eligibleHeads.map((member) => (
                <option key={member.id} value={member.id}>
                  {member.firstName} {member.lastName} — {member.designation}
                </option>
              ))}
            </select>
            {!usersQuery.isLoading && eligibleHeads.length === 0 ? (
              <p className="text-xs text-muted-foreground">
                No active employees are currently assigned to {department.departmentName}.
              </p>
            ) : null}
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
              {mutation.isPending ? <Loader /> : "Save head"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
