import { Users2 } from "lucide-react";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { Drawer, DrawerContent } from "@/components/ui/drawer";
import { Skeleton } from "@/components/ui/skeleton";
import { roleLabels } from "@/constants/roles";
import { selectCurrentUser } from "@/features/auth/selectors";
import { formatDate } from "@/lib/utils";
import { useDepartmentEmployeesQuery, useDepartmentQuery } from "../hooks/use-departments";

interface DepartmentDetailsDrawerProps {
  departmentId: string | null;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function DepartmentDetailsDrawer({
  departmentId,
  open,
  onOpenChange,
}: DepartmentDetailsDrawerProps) {
  const currentUser = useAppSelector(selectCurrentUser);
  const detailQuery = useDepartmentQuery(open ? departmentId : null);
  const department = detailQuery.data;

  const canViewEmployees =
    Boolean(department) &&
    Boolean(currentUser) &&
    (currentUser!.role !== "EMPLOYEE" ||
      currentUser!.department.toLowerCase() === department!.departmentName.toLowerCase());

  const employeesQuery = useDepartmentEmployeesQuery(
    open ? departmentId : null,
    canViewEmployees,
  );

  return (
    <Drawer open={open} onOpenChange={onOpenChange}>
      <DrawerContent className="max-w-lg overflow-y-auto">
        {detailQuery.isLoading ? (
          <div className="space-y-4 pt-6">
            <Skeleton className="h-8 w-2/3" />
            <Skeleton className="h-24 w-full" />
            <Skeleton className="h-40 w-full" />
          </div>
        ) : detailQuery.isError || !department ? (
          <div className="pt-8 text-sm text-danger">
            Could not load department details right now.
          </div>
        ) : (
          <div className="space-y-6 pt-2">
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline">{department.departmentCode}</Badge>
                <Badge variant={department.status === "ACTIVE" ? "success" : "outline"}>
                  {department.status}
                </Badge>
              </div>
              <h2 className="mt-3 text-2xl font-semibold">{department.departmentName}</h2>
              <p className="mt-2 text-sm text-muted-foreground">
                {department.description || "No description provided for this department."}
              </p>
            </div>

            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-base">Department overview</CardTitle>
                <CardDescription>Leadership, staffing count, and audit timestamps.</CardDescription>
              </CardHeader>
              <CardContent className="space-y-3 text-sm">
                <div className="flex items-center justify-between gap-4">
                  <span className="text-muted-foreground">Department head</span>
                  <span className="font-medium text-right">
                    {department.departmentHead
                      ? `${department.departmentHead.firstName} ${department.departmentHead.lastName} (${department.departmentHead.employeeId})`
                      : "Unassigned"}
                  </span>
                </div>
                <div className="flex items-center justify-between gap-4">
                  <span className="text-muted-foreground">Assigned employees</span>
                  <span className="font-medium">{department.employeeCount}</span>
                </div>
                <div className="flex items-center justify-between gap-4">
                  <span className="text-muted-foreground">Created</span>
                  <span>{formatDate(department.createdAt)}</span>
                </div>
                <div className="flex items-center justify-between gap-4">
                  <span className="text-muted-foreground">Last updated</span>
                  <span>{formatDate(department.updatedAt)}</span>
                </div>
              </CardContent>
            </Card>

            <Card>
              <CardHeader className="pb-3">
                <div className="flex items-center justify-between">
                  <div>
                    <CardTitle className="text-base">Assigned employees</CardTitle>
                    <CardDescription>Team members mapped to this department.</CardDescription>
                  </div>
                  <Users2 className="h-4 w-4 text-muted-foreground" />
                </div>
              </CardHeader>
              <CardContent className="space-y-3">
                {!canViewEmployees ? (
                  <p className="rounded-xl border border-dashed border-border/70 p-4 text-sm text-muted-foreground">
                    Employee rosters for other departments are restricted to HR administrators and
                    managers.
                  </p>
                ) : employeesQuery.isLoading ? (
                  <div className="space-y-2">
                    <Skeleton className="h-14" />
                    <Skeleton className="h-14" />
                  </div>
                ) : employeesQuery.isError ? (
                  <p className="text-sm text-danger">
                    Unable to load employees for this department.
                  </p>
                ) : (employeesQuery.data ?? []).length === 0 ? (
                  <p className="rounded-xl border border-dashed border-border/70 p-4 text-sm text-muted-foreground">
                    No employees are currently assigned to this department.
                  </p>
                ) : (
                  (employeesQuery.data ?? []).map((member) => (
                    <div
                      className="flex items-center justify-between gap-3 rounded-xl border border-border/70 bg-background/60 p-3"
                      key={member.id}
                    >
                      <div className="min-w-0">
                        <p className="truncate font-medium">
                          {member.firstName} {member.lastName}
                        </p>
                        <p className="truncate text-xs text-muted-foreground">
                          {member.designation} | {roleLabels[member.role]}
                        </p>
                      </div>
                      <Badge
                        variant={
                          member.status === "ACTIVE"
                            ? "success"
                            : member.status === "INVITED"
                              ? "warning"
                              : "danger"
                        }
                      >
                        {member.status}
                      </Badge>
                    </div>
                  ))
                )}
              </CardContent>
            </Card>
          </div>
        )}
      </DrawerContent>
    </Drawer>
  );
}
