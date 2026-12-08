import { zodResolver } from "@hookform/resolvers/zod";
import { useEffect } from "react";
import { useForm } from "react-hook-form";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { z } from "zod";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { ErrorState } from "@/components/ui/error-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { PageHeader } from "@/components/ui/page-header";
import { Skeleton } from "@/components/ui/skeleton";
import { roleLabels } from "@/constants/roles";
import { extractApiError } from "@/features/departments/lib/api-error";
import {
  useMyEmployeeProfileQuery,
  useUpdateSelfProfileMutation,
} from "@/features/employees/hooks/use-employees";
import { useEmployeeDocumentsOverviewQuery } from "@/features/documents/hooks/use-documents";
import { formatDate } from "@/lib/utils";

const selfProfileSchema = z.object({
  phoneNumber: z
    .string()
    .trim()
    .min(6, "Phone number must be at least 6 characters.")
    .max(32),
  alternatePhoneNumber: z.string().trim().max(32).optional().or(z.literal("")),
  address: z.string().trim().max(500).optional().or(z.literal("")),
  profilePhotoUrl: z.string().trim().max(500).optional().or(z.literal("")),
  emergencyContactName: z.string().trim().max(120).optional().or(z.literal("")),
  emergencyContactPhone: z.string().trim().max(32).optional().or(z.literal("")),
  skillsInput: z.string().optional().or(z.literal("")),
});

type SelfProfileValues = z.infer<typeof selfProfileSchema>;

export function MyProfilePage() {
  const navigate = useNavigate();
  const profileQuery = useMyEmployeeProfileQuery();
  const updateMutation = useUpdateSelfProfileMutation();
  const docsOverviewQuery = useEmployeeDocumentsOverviewQuery(profileQuery.data?.id ?? null);

  const form = useForm<SelfProfileValues>({
    resolver: zodResolver(selfProfileSchema),
    defaultValues: {
      phoneNumber: "",
      alternatePhoneNumber: "",
      address: "",
      profilePhotoUrl: "",
      emergencyContactName: "",
      emergencyContactPhone: "",
      skillsInput: "",
    },
  });

  const profile = profileQuery.data;

  useEffect(() => {
    if (!profile) {
      return;
    }
    form.reset({
      phoneNumber: profile.phoneNumber,
      alternatePhoneNumber: profile.alternatePhoneNumber ?? "",
      address: profile.address ?? "",
      profilePhotoUrl: profile.profilePhotoUrl ?? "",
      emergencyContactName: profile.emergencyContactName ?? "",
      emergencyContactPhone: profile.emergencyContactPhone ?? "",
      skillsInput: profile.skills.join(", "),
    });
  }, [form, profile]);

  async function onSubmit(values: SelfProfileValues) {
    const skills = (values.skillsInput ?? "")
      .split(",")
      .map((item) => item.trim())
      .filter(Boolean);

    try {
      await updateMutation.mutateAsync({
        phoneNumber: values.phoneNumber.trim(),
        alternatePhoneNumber: values.alternatePhoneNumber?.trim() || null,
        address: values.address?.trim() || null,
        profilePhotoUrl: values.profilePhotoUrl?.trim() || null,
        emergencyContactName: values.emergencyContactName?.trim() || null,
        emergencyContactPhone: values.emergencyContactPhone?.trim() || null,
        skills,
      });
      toast.success("Your profile details were updated.");
    } catch (error) {
      const { message, fieldErrors } = extractApiError(
        error,
        "Could not update your profile.",
      );
      for (const [field, errMsg] of Object.entries(fieldErrors)) {
        if (field in selfProfileSchema.shape) {
          form.setError(field as keyof SelfProfileValues, {
            type: "server",
            message: errMsg,
          });
        }
      }
      toast.error(message);
    }
  }

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Self service"
        title="My profile"
        description="View your employment summary and keep your contact and emergency details up to date."
      />

      {profileQuery.isLoading ? (
        <div className="grid gap-6 lg:grid-cols-[1fr_1.4fr]">
          <Skeleton className="h-80" />
          <Skeleton className="h-80" />
        </div>
      ) : profileQuery.isError || !profile ? (
        <ErrorState
          description="Your employee profile could not be loaded right now."
          onRetry={() => profileQuery.refetch()}
          title="Profile unavailable"
        />
      ) : (
        <div className="grid gap-6 lg:grid-cols-[1fr_1.4fr]">
          <Card>
            <CardHeader>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline">{profile.employeeCode}</Badge>
                <Badge
                  variant={
                    profile.employmentStatus === "ACTIVE"
                      ? "success"
                      : profile.employmentStatus === "ON_LEAVE"
                        ? "warning"
                        : "danger"
                  }
                >
                  {profile.employmentStatus}
                </Badge>
              </div>
              <CardTitle className="pt-2">
                {profile.firstName} {profile.lastName}
              </CardTitle>
              <CardDescription>
                {profile.designation} | {roleLabels[profile.role]}
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-3 text-sm">
              <div className="flex justify-between gap-4">
                <span className="text-muted-foreground">Work email</span>
                <span className="font-medium">{profile.email}</span>
              </div>
              <div className="flex justify-between gap-4">
                <span className="text-muted-foreground">Department</span>
                <span className="font-medium">
                  {profile.department
                    ? `${profile.department.departmentName} (${profile.department.departmentCode})`
                    : "Unassigned"}
                </span>
              </div>
              <div className="flex justify-between gap-4">
                <span className="text-muted-foreground">Reporting manager</span>
                <span className="font-medium text-right">
                  {profile.reportingManager
                    ? `${profile.reportingManager.firstName} ${profile.reportingManager.lastName}`
                    : "None"}
                </span>
              </div>
              <div className="flex justify-between gap-4">
                <span className="text-muted-foreground">Employment type</span>
                <span>{profile.employmentType.replace("_", " ")}</span>
              </div>
              <div className="flex justify-between gap-4">
                <span className="text-muted-foreground">Date of joining</span>
                <span>{formatDate(profile.dateOfJoining)}</span>
              </div>
              <div className="flex justify-between gap-4">
                <span className="text-muted-foreground">Work location</span>
                <span>{profile.workLocation || "Not specified"}</span>
              </div>

              {docsOverviewQuery.data ? (
                <div className="mt-4 space-y-2 border-t border-border pt-4">
                  <div className="flex items-center justify-between">
                    <span className="font-semibold">My Documents Summary</span>
                    <Button size="sm" variant="outline" onClick={() => navigate("/documents")}>
                      Manage Documents
                    </Button>
                  </div>
                  <div className="flex flex-wrap gap-2 text-xs">
                    <Badge variant="success">{docsOverviewQuery.data.verifiedCount} verified</Badge>
                    <Badge variant="warning">{docsOverviewQuery.data.pendingCount} pending review</Badge>
                    {docsOverviewQuery.data.rejectedCount > 0 ? (
                      <Badge variant="danger">{docsOverviewQuery.data.rejectedCount} rejected</Badge>
                    ) : null}
                    {docsOverviewQuery.data.pendingRequestsCount > 0 ? (
                      <Badge variant="warning">{docsOverviewQuery.data.pendingRequestsCount} open requests</Badge>
                    ) : null}
                  </div>
                  {docsOverviewQuery.data.missingRequiredCategories.length > 0 ? (
                    <p className="text-xs text-warning">
                      Missing required: {docsOverviewQuery.data.missingRequiredCategories.join(", ")}
                    </p>
                  ) : null}
                </div>
              ) : null}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Personal &amp; emergency details</CardTitle>
              <CardDescription>
                Protected employment fields are managed by HR. You may update your contact
                information and skills below.
              </CardDescription>
            </CardHeader>
            <CardContent>
              <form className="space-y-4" onSubmit={form.handleSubmit(onSubmit)}>
                <div className="grid gap-4 sm:grid-cols-2">
                  <div className="space-y-1.5">
                    <Label htmlFor="selfPhone">Phone number</Label>
                    <Input id="selfPhone" {...form.register("phoneNumber")} />
                    {form.formState.errors.phoneNumber ? (
                      <p className="text-xs text-danger">
                        {form.formState.errors.phoneNumber.message}
                      </p>
                    ) : null}
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="selfAltPhone">Alternate phone</Label>
                    <Input id="selfAltPhone" {...form.register("alternatePhoneNumber")} />
                  </div>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="selfAddress">Address</Label>
                  <Input id="selfAddress" {...form.register("address")} />
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="selfPhoto">Profile photo URL</Label>
                  <Input
                    id="selfPhoto"
                    placeholder="https://example.com/avatar.png"
                    {...form.register("profilePhotoUrl")}
                  />
                </div>

                <div className="grid gap-4 sm:grid-cols-2">
                  <div className="space-y-1.5">
                    <Label htmlFor="selfEmergencyName">Emergency contact name</Label>
                    <Input id="selfEmergencyName" {...form.register("emergencyContactName")} />
                  </div>
                  <div className="space-y-1.5">
                    <Label htmlFor="selfEmergencyPhone">Emergency contact phone</Label>
                    <Input id="selfEmergencyPhone" {...form.register("emergencyContactPhone")} />
                  </div>
                </div>

                <div className="space-y-1.5">
                  <Label htmlFor="selfSkills">Skills (comma-separated)</Label>
                  <Input id="selfSkills" {...form.register("skillsInput")} />
                </div>

                <div className="flex justify-end pt-2">
                  <Button disabled={updateMutation.isPending} type="submit">
                    {updateMutation.isPending ? <Loader /> : "Save profile changes"}
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        </div>
      )}
    </div>
  );
}
