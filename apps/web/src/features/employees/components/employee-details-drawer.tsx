import { useNavigate } from "react-router-dom";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Drawer, DrawerContent } from "@/components/ui/drawer";
import { Skeleton } from "@/components/ui/skeleton";
import { roleLabels } from "@/constants/roles";
import { useAppSelector } from "@/app/hooks";
import { selectCurrentUser } from "@/features/auth/selectors";
import { documentsApi } from "@/features/documents/api/documents-api";
import { useEmployeeDocumentsOverviewQuery } from "@/features/documents/hooks/use-documents";
import { getDocumentStatusVariant, triggerBlobDownload } from "@/features/documents/lib/documents-format";
import { formatDate } from "@/lib/utils";
import { useEmployeeQuery } from "../hooks/use-employees";

interface EmployeeDetailsDrawerProps {
  employeeId: string | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function EmployeeDetailsDrawer({
  employeeId,
  open,
  onOpenChange,
}: EmployeeDetailsDrawerProps) {
  const navigate = useNavigate();
  const currentUser = useAppSelector(selectCurrentUser);
  const isHrOrAdmin = currentUser?.role === "SUPER_ADMIN" || currentUser?.role === "HR_ADMIN";
  const query = useEmployeeQuery(open ? employeeId : null);
  const docsOverviewQuery = useEmployeeDocumentsOverviewQuery(open ? employeeId : null, isHrOrAdmin);
  const emp = query.data;
  const docsOverview = docsOverviewQuery.data;

  return (
    <Drawer open={open} onOpenChange={onOpenChange}>
      <DrawerContent className="max-w-lg overflow-y-auto">
        {query.isLoading ? (
          <div className="space-y-4 pt-6">
            <Skeleton className="h-8 w-2/3" />
            <Skeleton className="h-28 w-full" />
            <Skeleton className="h-36 w-full" />
          </div>
        ) : query.isError || !emp ? (
          <div className="pt-8 text-sm text-danger">
            Could not load employee details right now.
          </div>
        ) : (
          <div className="space-y-5 pt-2">
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline">{emp.employeeCode}</Badge>
                <Badge
                  variant={
                    emp.employmentStatus === "ACTIVE"
                      ? "success"
                      : emp.employmentStatus === "ON_LEAVE"
                        ? "warning"
                        : "danger"
                  }
                >
                  {emp.employmentStatus}
                </Badge>
                <Badge variant="outline">{roleLabels[emp.role]}</Badge>
              </div>
              <h2 className="mt-3 text-2xl font-semibold">
                {emp.firstName} {emp.lastName}
              </h2>
              <p className="text-sm text-muted-foreground">{emp.designation}</p>
            </div>

            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-base">Employment</CardTitle>
                <CardDescription>Department, reporting line, and tenure details.</CardDescription>
              </CardHeader>
              <CardContent className="space-y-2.5 text-sm">
                <div className="flex justify-between gap-4">
                  <span className="text-muted-foreground">Department</span>
                  <span className="font-medium">
                    {emp.department
                      ? `${emp.department.departmentName} (${emp.department.departmentCode})`
                      : "Unassigned"}
                  </span>
                </div>
                <div className="flex justify-between gap-4">
                  <span className="text-muted-foreground">Reporting manager</span>
                  <span className="font-medium text-right">
                    {emp.reportingManager
                      ? `${emp.reportingManager.firstName} ${emp.reportingManager.lastName} (${emp.reportingManager.employeeCode})`
                      : "None"}
                  </span>
                </div>
                <div className="flex justify-between gap-4">
                  <span className="text-muted-foreground">Employment type</span>
                  <span>{emp.employmentType.replace("_", " ")}</span>
                </div>
                <div className="flex justify-between gap-4">
                  <span className="text-muted-foreground">Date of joining</span>
                  <span>{formatDate(emp.dateOfJoining)}</span>
                </div>
                <div className="flex justify-between gap-4">
                  <span className="text-muted-foreground">Work location</span>
                  <span>{emp.workLocation || "Not specified"}</span>
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-base">Personal &amp; contact</CardTitle>
              </CardHeader>
              <CardContent className="space-y-2.5 text-sm">
                <div className="flex justify-between gap-4">
                  <span className="text-muted-foreground">Email</span>
                  <span className="font-medium">{emp.email}</span>
                </div>
                <div className="flex justify-between gap-4">
                  <span className="text-muted-foreground">Phone</span>
                  <span>{emp.phoneNumber}</span>
                </div>
                {emp.alternatePhoneNumber ? (
                  <div className="flex justify-between gap-4">
                    <span className="text-muted-foreground">Alternate phone</span>
                    <span>{emp.alternatePhoneNumber}</span>
                  </div>
                ) : null}
                {emp.dateOfBirth ? (
                  <div className="flex justify-between gap-4">
                    <span className="text-muted-foreground">Date of birth</span>
                    <span>{formatDate(emp.dateOfBirth)}</span>
                  </div>
                ) : null}
                {emp.address ? (
                  <div className="flex justify-between gap-4">
                    <span className="text-muted-foreground">Address</span>
                    <span className="text-right">{emp.address}</span>
                  </div>
                ) : null}
                {emp.emergencyContactName || emp.emergencyContactPhone ? (
                  <div className="flex justify-between gap-4">
                    <span className="text-muted-foreground">Emergency contact</span>
                    <span className="text-right">
                      {[emp.emergencyContactName, emp.emergencyContactPhone]
                        .filter(Boolean)
                        .join(" | ")}
                    </span>
                  </div>
                ) : null}
              </CardContent>
            </Card>

            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-base">Skills</CardTitle>
              </CardHeader>
              <CardContent>
                {emp.skills.length === 0 ? (
                  <p className="text-sm text-muted-foreground">No skills recorded.</p>
                ) : (
                  <div className="flex flex-wrap gap-2">
                    {emp.skills.map((skill) => (
                      <Badge key={skill} variant="default">
                        {skill}
                      </Badge>
                    ))}
                  </div>
                )}
              </CardContent>
            </Card>

            {isHrOrAdmin && docsOverview ? (
              <Card>
                <CardHeader className="flex flex-row items-center justify-between pb-3">
                  <div>
                    <CardTitle className="text-base">Documents &amp; Onboarding Records</CardTitle>
                    <CardDescription>
                      Verified {docsOverview.verifiedCount} • Pending {docsOverview.pendingCount} •
                      Rejected {docsOverview.rejectedCount}
                    </CardDescription>
                  </div>
                  <Button size="sm" variant="outline" onClick={() => navigate("/documents")}>
                    Open Workspace
                  </Button>
                </CardHeader>
                <CardContent className="space-y-3 text-xs">
                  {docsOverview.missingRequiredCategories.length > 0 ? (
                    <div className="rounded-xl border border-warning/40 bg-warning/10 p-2.5 text-warning">
                      Missing required categories: {docsOverview.missingRequiredCategories.join(", ")}
                    </div>
                  ) : (
                    <div className="rounded-xl border border-success/40 bg-success/10 p-2.5 text-success">
                      All configured required employee document categories verified.
                    </div>
                  )}

                  {docsOverview.documents.slice(0, 4).map((d) => (
                    <div key={d.id} className="flex items-center justify-between rounded-xl border border-border p-2.5">
                      <div>
                        <div className="font-medium">{d.title}</div>
                        <div className="text-muted-foreground">
                          {d.documentCode} • v{d.currentVersion}
                        </div>
                      </div>
                      <Badge variant={getDocumentStatusVariant(d.status)}>
                        {d.status.replace(/_/g, " ")}
                      </Badge>
                    </div>
                  ))}

                  {[...docsOverview.recruitmentDocuments, ...docsOverview.payrollDocuments].map((ext) => (
                    <div key={ext.referenceId} className="flex items-center justify-between rounded-xl border border-border p-2.5">
                      <div>
                        <div className="font-medium">{ext.title}</div>
                        <div className="text-muted-foreground">
                          {ext.categoryLabel} • {ext.code}
                        </div>
                      </div>
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={async () => {
                          try {
                            const blob = await documentsApi.fetchExternalBlob(ext.downloadEndpoint);
                            triggerBlobDownload(blob, `${ext.code}.pdf`);
                          } catch {
                            navigate("/documents");
                          }
                        }}
                      >
                        Download
                      </Button>
                    </div>
                  ))}
                </CardContent>
              </Card>
            ) : null}
          </div>
        )}
      </DrawerContent>
    </Drawer>
  );
}
