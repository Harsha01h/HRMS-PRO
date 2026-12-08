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
import { useDepartmentsQuery } from "@/features/departments/hooks/use-departments";
import { extractApiError } from "@/features/departments/lib/api-error";
import type { Employee } from "@/types/employee";
import {
  useCreateEmployeeMutation,
  useEmployeesQuery,
  useUpdateEmployeeMutation,
} from "../hooks/use-employees";

const employeeSchema = z.object({
  employeeCode: z
    .string()
    .trim()
    .min(2, "Employee code must be at least 2 characters.")
    .max(32, "Employee code must not exceed 32 characters.")
    .regex(/^[A-Za-z0-9_-]+$/, "Use only letters, numbers, hyphens, and underscores."),
  firstName: z.string().trim().min(1, "First name is required.").max(80),
  lastName: z.string().trim().min(1, "Last name is required.").max(80),
  dateOfBirth: z.string().optional().or(z.literal("")),
  gender: z
    .enum(["", "MALE", "FEMALE", "NON_BINARY", "PREFER_NOT_TO_SAY"])
    .optional(),
  email: z.string().trim().email("Enter a valid email address.").max(160),
  phoneNumber: z
    .string()
    .trim()
    .min(6, "Phone number must be at least 6 characters.")
    .max(32),
  alternatePhoneNumber: z.string().trim().max(32).optional().or(z.literal("")),
  address: z.string().trim().max(500).optional().or(z.literal("")),
  profilePhotoUrl: z.string().trim().max(500).optional().or(z.literal("")),
  departmentId: z.string().optional().or(z.literal("")),
  designation: z
    .string()
    .trim()
    .min(2, "Designation must be at least 2 characters.")
    .max(120),
  employmentType: z.enum(["FULL_TIME", "PART_TIME", "CONTRACT", "INTERN"]),
  dateOfJoining: z.string().min(1, "Date of joining is required."),
  reportingManagerId: z.string().optional().or(z.literal("")),
  workLocation: z.string().trim().max(120).optional().or(z.literal("")),
  employmentStatus: z.enum(["ACTIVE", "INACTIVE", "ON_LEAVE", "TERMINATED"]),
  emergencyContactName: z.string().trim().max(120).optional().or(z.literal("")),
  emergencyContactPhone: z.string().trim().max(32).optional().or(z.literal("")),
  skillsInput: z.string().optional().or(z.literal("")),
});

type EmployeeFormValues = z.infer<typeof employeeSchema>;

interface EmployeeFormDialogProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  employee: Employee | null;
}

export function EmployeeFormDialog({
  open,
  onOpenChange,
  employee,
}: EmployeeFormDialogProps) {
  const isEditing = Boolean(employee);
  const createMutation = useCreateEmployeeMutation();
  const updateMutation = useUpdateEmployeeMutation();

  const departmentsQuery = useDepartmentsQuery({
    page: 0,
    size: 100,
    sortBy: "departmentName",
    sortDir: "asc",
    status: "ALL",
  });
  const managersQuery = useEmployeesQuery(
    {
      page: 0,
      size: 100,
      sortBy: "name",
      sortDir: "asc",
    },
    open,
  );

  const form = useForm<EmployeeFormValues>({
    resolver: zodResolver(employeeSchema),
    defaultValues: {
      employeeCode: "",
      firstName: "",
      lastName: "",
      dateOfBirth: "",
      gender: "",
      email: "",
      phoneNumber: "",
      alternatePhoneNumber: "",
      address: "",
      profilePhotoUrl: "",
      departmentId: "",
      designation: "",
      employmentType: "FULL_TIME",
      dateOfJoining: new Date().toISOString().slice(0, 10),
      reportingManagerId: "",
      workLocation: "",
      employmentStatus: "ACTIVE",
      emergencyContactName: "",
      emergencyContactPhone: "",
      skillsInput: "",
    },
  });

  useEffect(() => {
    if (!open) {
      return;
    }
    if (employee) {
      form.reset({
        employeeCode: employee.employeeCode,
        firstName: employee.firstName,
        lastName: employee.lastName,
        dateOfBirth: employee.dateOfBirth ?? "",
        gender: employee.gender ?? "",
        email: employee.email,
        phoneNumber: employee.phoneNumber,
        alternatePhoneNumber: employee.alternatePhoneNumber ?? "",
        address: employee.address ?? "",
        profilePhotoUrl: employee.profilePhotoUrl ?? "",
        departmentId: employee.department?.id ?? "",
        designation: employee.designation,
        employmentType: employee.employmentType,
        dateOfJoining: employee.dateOfJoining,
        reportingManagerId: employee.reportingManager?.id ?? "",
        workLocation: employee.workLocation ?? "",
        employmentStatus: employee.employmentStatus,
        emergencyContactName: employee.emergencyContactName ?? "",
        emergencyContactPhone: employee.emergencyContactPhone ?? "",
        skillsInput: employee.skills.join(", "),
      });
    } else {
      form.reset({
        employeeCode: "",
        firstName: "",
        lastName: "",
        dateOfBirth: "",
        gender: "",
        email: "",
        phoneNumber: "",
        alternatePhoneNumber: "",
        address: "",
        profilePhotoUrl: "",
        departmentId: "",
        designation: "",
        employmentType: "FULL_TIME",
        dateOfJoining: new Date().toISOString().slice(0, 10),
        reportingManagerId: "",
        workLocation: "",
        employmentStatus: "ACTIVE",
        emergencyContactName: "",
        emergencyContactPhone: "",
        skillsInput: "",
      });
    }
  }, [employee, form, open]);

  const availableDepartments = (departmentsQuery.data?.items ?? []).filter(
    (dept) => dept.status === "ACTIVE" || dept.id === employee?.department?.id,
  );
  const availableManagers = (managersQuery.data?.items ?? []).filter(
    (candidate) =>
      candidate.id !== employee?.id &&
      (candidate.employmentStatus === "ACTIVE" ||
        candidate.employmentStatus === "ON_LEAVE"),
  );

  const isPending = createMutation.isPending || updateMutation.isPending;

  async function onSubmit(values: EmployeeFormValues) {
    const skills = (values.skillsInput ?? "")
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean);

    const payload = {
      employeeCode: values.employeeCode.trim().toUpperCase(),
      firstName: values.firstName.trim(),
      lastName: values.lastName.trim(),
      dateOfBirth: values.dateOfBirth || null,
      gender: values.gender ? values.gender : null,
      email: values.email.trim(),
      phoneNumber: values.phoneNumber.trim(),
      alternatePhoneNumber: values.alternatePhoneNumber?.trim() || null,
      address: values.address?.trim() || null,
      profilePhotoUrl: values.profilePhotoUrl?.trim() || null,
      departmentId: values.departmentId || null,
      designation: values.designation.trim(),
      employmentType: values.employmentType,
      dateOfJoining: values.dateOfJoining,
      reportingManagerId: values.reportingManagerId || null,
      workLocation: values.workLocation?.trim() || null,
      employmentStatus: values.employmentStatus,
      emergencyContactName: values.emergencyContactName?.trim() || null,
      emergencyContactPhone: values.emergencyContactPhone?.trim() || null,
      skills,
    };

    try {
      if (employee) {
        await updateMutation.mutateAsync({ id: employee.id, payload });
        toast.success(`Updated employee "${payload.firstName} ${payload.lastName}".`);
      } else {
        await createMutation.mutateAsync(payload);
        toast.success(`Created employee "${payload.firstName} ${payload.lastName}".`);
      }
      onOpenChange(false);
    } catch (error) {
      const { message, fieldErrors } = extractApiError(
        error,
        isEditing ? "Failed to update employee." : "Failed to create employee.",
      );
      for (const [field, errorMessage] of Object.entries(fieldErrors)) {
        if (field in employeeSchema.shape) {
          form.setError(field as keyof EmployeeFormValues, {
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
      <DialogContent className="max-h-[90vh] max-w-3xl overflow-y-auto">
        <DialogHeader>
          <DialogTitle>{isEditing ? "Edit employee" : "Add employee"}</DialogTitle>
          <DialogDescription>
            {isEditing
              ? "Update employee profile, department assignment, and reporting lines."
              : "Create a new employee record linked to an organization user account."}
          </DialogDescription>
        </DialogHeader>

        <form className="mt-4 space-y-6" onSubmit={form.handleSubmit(onSubmit)}>
          {form.formState.errors.root ? (
            <div className="rounded-xl border border-danger/40 bg-danger/10 px-4 py-3 text-sm text-danger">
              {form.formState.errors.root.message}
            </div>
          ) : null}

          <section className="space-y-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
              1. Personal information
            </h3>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="empFirstName">First name</Label>
                <Input id="empFirstName" {...form.register("firstName")} />
                {form.formState.errors.firstName ? (
                  <p className="text-xs text-danger">{form.formState.errors.firstName.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empLastName">Last name</Label>
                <Input id="empLastName" {...form.register("lastName")} />
                {form.formState.errors.lastName ? (
                  <p className="text-xs text-danger">{form.formState.errors.lastName.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empDob">Date of birth</Label>
                <Input id="empDob" type="date" {...form.register("dateOfBirth")} />
                {form.formState.errors.dateOfBirth ? (
                  <p className="text-xs text-danger">{form.formState.errors.dateOfBirth.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empGender">Gender</Label>
                <select
                  className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm"
                  id="empGender"
                  {...form.register("gender")}
                >
                  <option value="">Not specified</option>
                  <option value="FEMALE">Female</option>
                  <option value="MALE">Male</option>
                  <option value="NON_BINARY">Non-binary</option>
                  <option value="PREFER_NOT_TO_SAY">Prefer not to say</option>
                </select>
              </div>
              <div className="space-y-1.5 sm:col-span-2">
                <Label htmlFor="empPhotoUrl">Profile photo URL</Label>
                <Input
                  id="empPhotoUrl"
                  placeholder="https://example.com/avatar.png"
                  {...form.register("profilePhotoUrl")}
                />
              </div>
            </div>
          </section>

          <section className="space-y-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
              2. Contact information
            </h3>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="empEmail">Work email</Label>
                <Input id="empEmail" type="email" {...form.register("email")} />
                {form.formState.errors.email ? (
                  <p className="text-xs text-danger">{form.formState.errors.email.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empPhone">Phone number</Label>
                <Input id="empPhone" {...form.register("phoneNumber")} />
                {form.formState.errors.phoneNumber ? (
                  <p className="text-xs text-danger">{form.formState.errors.phoneNumber.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empAltPhone">Alternate phone</Label>
                <Input id="empAltPhone" {...form.register("alternatePhoneNumber")} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empAddress">Address</Label>
                <Input id="empAddress" {...form.register("address")} />
              </div>
            </div>
          </section>

          <section className="space-y-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
              3. Employment information
            </h3>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="empCode">Employee code</Label>
                <Input
                  id="empCode"
                  placeholder="e.g. EMP-0005"
                  {...form.register("employeeCode")}
                  onChange={(event) =>
                    form.setValue("employeeCode", event.target.value.toUpperCase(), {
                      shouldValidate: true,
                    })
                  }
                />
                {form.formState.errors.employeeCode ? (
                  <p className="text-xs text-danger">{form.formState.errors.employeeCode.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empDesignation">Designation</Label>
                <Input id="empDesignation" {...form.register("designation")} />
                {form.formState.errors.designation ? (
                  <p className="text-xs text-danger">{form.formState.errors.designation.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empType">Employment type</Label>
                <select
                  className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm"
                  id="empType"
                  {...form.register("employmentType")}
                >
                  <option value="FULL_TIME">Full-time</option>
                  <option value="PART_TIME">Part-time</option>
                  <option value="CONTRACT">Contract</option>
                  <option value="INTERN">Intern</option>
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empJoining">Date of joining</Label>
                <Input id="empJoining" type="date" {...form.register("dateOfJoining")} />
                {form.formState.errors.dateOfJoining ? (
                  <p className="text-xs text-danger">{form.formState.errors.dateOfJoining.message}</p>
                ) : null}
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empLocation">Work location</Label>
                <Input id="empLocation" placeholder="e.g. Bengaluru HQ" {...form.register("workLocation")} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empStatus">Employment status</Label>
                <select
                  className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm"
                  id="empStatus"
                  {...form.register("employmentStatus")}
                >
                  <option value="ACTIVE">ACTIVE</option>
                  <option value="ON_LEAVE">ON_LEAVE</option>
                  <option value="INACTIVE">INACTIVE</option>
                  <option value="TERMINATED">TERMINATED</option>
                </select>
              </div>
              <div className="space-y-1.5 sm:col-span-2">
                <Label htmlFor="empSkills">Skills (comma-separated)</Label>
                <Input id="empSkills" placeholder="React, Spring Boot, PostgreSQL" {...form.register("skillsInput")} />
              </div>
            </div>
          </section>

          <section className="space-y-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
              4. Department &amp; reporting manager
            </h3>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="empDepartment">Department</Label>
                <select
                  className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm"
                  disabled={departmentsQuery.isLoading}
                  id="empDepartment"
                  {...form.register("departmentId")}
                >
                  <option value="">Unassigned</option>
                  {availableDepartments.map((dept) => (
                    <option key={dept.id} value={dept.id}>
                      {dept.departmentName} ({dept.departmentCode})
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empManager">Reporting manager</Label>
                <select
                  className="flex h-11 w-full rounded-xl border border-border bg-background/80 px-3 py-2 text-sm"
                  disabled={managersQuery.isLoading}
                  id="empManager"
                  {...form.register("reportingManagerId")}
                >
                  <option value="">No manager</option>
                  {availableManagers.map((mgr) => (
                    <option key={mgr.id} value={mgr.id}>
                      {mgr.firstName} {mgr.lastName} ({mgr.employeeCode})
                    </option>
                  ))}
                </select>
              </div>
            </div>
          </section>

          <section className="space-y-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-muted-foreground">
              5. Emergency contact
            </h3>
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="empEmergencyName">Contact name</Label>
                <Input id="empEmergencyName" {...form.register("emergencyContactName")} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="empEmergencyPhone">Contact phone</Label>
                <Input id="empEmergencyPhone" {...form.register("emergencyContactPhone")} />
              </div>
            </div>
          </section>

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
              {isPending ? <Loader /> : isEditing ? "Save changes" : "Create employee"}
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  );
}
