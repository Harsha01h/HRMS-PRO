import { zodResolver } from "@hookform/resolvers/zod";
import { useEffect } from "react";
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
import { useUsersQuery } from "@/features/users/hooks/use-users-query";
import type { Department } from "@/types/department";
import {
  useCreateDepartmentMutation,
  useUpdateDepartmentMutation,
} from "../hooks/use-departments";
import { extractApiError } from "../lib/api-error";

const departmentSchema = z.object({
  departmentName: z
    .string()
    .trim()
    .min(2, "Department name must be at least 2 characters.")
    .max(120, "Department name must not exceed 120 characters."),
  departmentCode: z
    .string()
    .trim()
    .min(2, "Department code must be at least 2 characters.")
    .max(32, "Department code must not exceed 32 characters.")
    .regex(
      /^[A-Za-z0-9_-]+$/,
      "Department code may contain only letters, numbers, hyphens, and underscores.",
    ),
  description: z
    .string()
    .trim()
    .max(500, "Description must not exceed 500 characters.")
    .optional()
    .or(z.literal("")),
  departmentHeadId: z.string().optional().or(z.literal("")),
  status: z.enum(["ACTIVE", "INACTIVE"]),
});

type DepartmentFormValues = z.infer<typeof departmentSchema>;

interface DepartmentFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  department: Department | null;
}

export function DepartmentFormDialog({
  open,
  onOpenChange,
  department,
}: DepartmentFormDialogProps) {
  const isEditing = Boolean(department);
  const usersQuery = useUsersQuery({ enabled: open });
  const createMutation = useCreateDepartmentMutation();
  const updateMutation = useUpdateDepartmentMutation();

  const form = useForm<DepartmentFormValues>({
    resolver: zodResolver(departmentSchema),
    defaultValues: {
      departmentName: "",
      departmentCode: "",
      description: "",
      departmentHeadId: "",
      status: "ACTIVE",
    },
  });

  const watchedName = form.watch("departmentName");
  const matchTargetName = isEditing
    ? department!.departmentName
    : watchedName.trim();

  const eligibleHeads = (usersQuery.data ?? []).filter(
    (user) =>
      user.status === "ACTIVE" &&
      matchTargetName.length > 0 &&
      user.department.toLowerCase() === matchTargetName.toLowerCase(),
  );

  useEffect(() => {
    if (!open) {
      return;
    }
    if (department) {
      form.reset({
        departmentName: department.departmentName,
        departmentCode: department.departmentCode,
        description: department.description ?? "",
        departmentHeadId: department.departmentHead?.id ?? "",
        status: department.status,
      });
    } else {
      form.reset({
        departmentName: "",
        departmentCode: "",
        description: "",
        departmentHeadId: "",
        status: "ACTIVE",
      });
    }
  }, [department, form, open]);

  const isPending = createMutation.isPending || updateMutation.isPending;

  async function onSubmit(values: DepartmentFormValues) {
    const payload = {
      departmentName: values.departmentName.trim(),
      departmentCode: values.departmentCode.trim().toUpperCase(),
      description: values.description?.trim() || null,
      departmentHeadId: values.departmentHeadId || null,
      status: values.status,
    };

    try {
      if (department) {
        await updateMutation.mutateAsync({ id: department.id, payload });
        toast.success(`Updated department "${payload.departmentName}".`);
      } else {
        await createMutation.mutateAsync(payload);
        toast.success(`Created department "${payload.departmentName}".`);
      }
      onOpenChange(false);
    } catch (error) {
      const { message, fieldErrors } = extractApiError(
        error,
        isEditing ? "Failed to update department." : "Failed to create department.",
      );
      for (const [field, errorMessage] of Object.entries(fieldErrors)) {
        if (field in departmentSchema.shape) {
          form.setError(field as keyof DepartmentFormValues, {
            type: "server",
            message: errorMessage,
          });
        }
      }
      form.setError("root", { type: "server", message });
      toast.error(message);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-w-xl">
        <DialogHeader>
          <DialogTitle>{isEditing ? "Edit department" : "Create department"}</DialogTitle>
          <DialogDescription>
            {isEditing
              ? "Update organizational details, status, and department leadership."
              : "Register a new department with a unique code and operational status."}
          </DialogDescription>
        </DialogHeader>
        <form className="mt-4 space-y-4" onSubmit={form.handleSubmit(onSubmit)}>
          {form.formState.errors.root ? (
            <div className="rounded-xl border border-danger/40 bg-danger/10 px-4 py-3 text-sm text-danger">
              {form.formState.errors.root.message}
            </div>
          ) : null}

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="departmentName">Department name</Label>
              <Input
                id="departmentName"
                placeholder="e.g. Engineering"
                {...form.register("departmentName")}
              />
              {form.formState.errors.departmentName ? (
                <p className="text-xs text-danger">
                  {form.formState.errors.departmentName.message}
                </p>
              ) : null}
            </div>

            <div className="space-y-2">
              <Label htmlFor="departmentCode">Department code</Label>
              <Input
                id="departmentCode"
                placeholder="e.g. ENG"
                {...form.register("departmentCode")}
                onChange={(event) => {
                  form.setValue("departmentCode", event.target.value.toUpperCase(), {
                    shouldValidate: true,
                  });
                }}
              />
              {form.formState.errors.departmentCode ? (
                <p className="text-xs text-danger">
                  {form.formState.errors.departmentCode.message}
                </p>
              ) : null}
            </div>
          </div>

          <div className="space-y-2">
            <Label htmlFor="description">Description</Label>
            <textarea
              className="flex min-h-[88px] w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm shadow-sm transition placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              id="description"
              placeholder="Briefly describe responsibilities and scope..."
              {...form.register("description")}
            />
            {form.formState.errors.description ? (
              <p className="text-xs text-danger">{form.formState.errors.description.message}</p>
            ) : null}
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div className="space-y-2">
              <Label htmlFor="departmentHeadId">Department head</Label>
              <select
                className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm shadow-sm transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:opacity-50"
                disabled={usersQuery.isLoading}
                id="departmentHeadId"
                {...form.register("departmentHeadId")}
              >
                <option value="">Unassigned</option>
                {eligibleHeads.map((member) => (
                  <option key={member.id} value={member.id}>
                    {member.firstName} {member.lastName} ({member.employeeId})
                  </option>
                ))}
              </select>
              <p className="text-xs text-muted-foreground">
                {eligibleHeads.length === 0
                  ? "Only active employees belonging to this department can be assigned as head."
                  : "Showing active employees assigned to this department."}
              </p>
              {form.formState.errors.departmentHeadId ? (
                <p className="text-xs text-danger">
                  {form.formState.errors.departmentHeadId.message}
                </p>
              ) : null}
            </div>

            <div className="space-y-2">
              <Label htmlFor="status">Status</Label>
              <select
                className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm shadow-sm transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
                id="status"
                {...form.register("status")}
              >
                <option value="ACTIVE">ACTIVE</option>
                <option value="INACTIVE">INACTIVE</option>
              </select>
              {form.formState.errors.status ? (
                <p className="text-xs text-danger">{form.formState.errors.status.message}</p>
              ) : null}
            </div>
          </div>

          <div className="flex justify-end gap-3 pt-2">
            <Button
              disabled={isPending}
              onClick={() => onOpenChange(false)}
              type="button"
              variant="outline"
            >
              Cancel
            </Button>
            <Button disabled={isPending} type="submit">
              {isPending ? <Loader /> : isEditing ? "Save changes" : "Create department"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
