import { useDeferredValue, useState } from "react";
import {
  BriefcaseBusiness,
  Eye,
  Pencil,
  Plus,
  ShieldAlert,
  UserX,
} from "lucide-react";
import { toast } from "sonner";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { ConfirmationDialog } from "@/components/ui/confirmation-dialog";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { PageHeader } from "@/components/ui/page-header";
import { Pagination } from "@/components/ui/pagination";
import { SearchInput } from "@/components/ui/search-input";
import { Skeleton } from "@/components/ui/skeleton";
import { selectCurrentUser } from "@/features/auth/selectors";
import { useDepartmentsQuery } from "@/features/departments/hooks/use-departments";
import { extractApiError } from "@/features/departments/lib/api-error";
import { EmployeeDetailsDrawer } from "@/features/employees/components/employee-details-drawer";
import { EmployeeFormDialog } from "@/features/employees/components/employee-form-dialog";
import { EmployeeStatusDialog } from "@/features/employees/components/employee-status-dialog";
import {
  useDeactivateEmployeeMutation,
  useEmployeesQuery,
} from "@/features/employees/hooks/use-employees";
import { formatDate } from "@/lib/utils";
import type {
  Employee,
  EmployeeSortField,
  EmploymentStatus,
  EmploymentType,
  SortDirection,
} from "@/types/employee";

const PAGE_SIZE = 10;

export function EmployeesPage() {
  const currentUser = useAppSelector(selectCurrentUser);
  const canManage =
    currentUser?.role === "SUPER_ADMIN" || currentUser?.role === "HR_ADMIN";

  const [searchValue, setSearchValue] = useState("");
  const deferredSearch = useDeferredValue(searchValue);
  const [departmentFilter, setDepartmentFilter] = useState("ALL");
  const [statusFilter, setStatusFilter] = useState<EmploymentStatus | "ALL">("ALL");
  const [typeFilter, setTypeFilter] = useState<EmploymentType | "ALL">("ALL");
  const [sortOption, setSortOption] = useState("name:asc");
  const [page, setPage] = useState(0);

  const [formOpen, setFormOpen] = useState(false);
  const [editingEmployee, setEditingEmployee] = useState<Employee | null>(null);
  const [statusTarget, setStatusTarget] = useState<Employee | null>(null);
  const [detailsEmployeeId, setDetailsEmployeeId] = useState<string | null>(null);
  const [deactivateTarget, setDeactivateTarget] = useState<Employee | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const [sortBy, sortDir] = sortOption.split(":") as [EmployeeSortField, SortDirection];

  const departmentsQuery = useDepartmentsQuery({
    page: 0,
    size: 100,
    sortBy: "departmentName",
    sortDir: "asc",
    status: "ALL",
  });

  const employeesQuery = useEmployeesQuery({
    search: deferredSearch,
    departmentId: departmentFilter,
    employmentStatus: statusFilter,
    employmentType: typeFilter,
    page,
    size: PAGE_SIZE,
    sortBy,
    sortDir,
  });

  const deactivateMutation = useDeactivateEmployeeMutation();

  function openCreateDialog() {
    setEditingEmployee(null);
    setFormOpen(true);
  }

  function openEditDialog(employee: Employee) {
    setEditingEmployee(employee);
    setFormOpen(true);
  }

  async function handleConfirmDeactivate() {
    if (!deactivateTarget) {
      return;
    }
    setActionError(null);
    try {
      await deactivateMutation.mutateAsync(deactivateTarget.id);
      toast.success(
        `Deactivated ${deactivateTarget.firstName} ${deactivateTarget.lastName}.`,
      );
      setDeactivateTarget(null);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to deactivate employee.");
      setActionError(parsed.message);
      toast.error(parsed.message);
    }
  }

  const columns: DataGridColumn<Employee>[] = [
    {
      key: "code",
      header: "Code",
      render: (row) => <Badge variant="outline">{row.employeeCode}</Badge>,
    },
    {
      key: "name",
      header: "Employee",
      render: (row) => (
        <div>
          <p className="font-medium">
            {row.firstName} {row.lastName}
          </p>
          <p className="text-xs text-muted-foreground">{row.email}</p>
        </div>
      ),
    },
    {
      key: "department",
      header: "Department",
      render: (row) => row.department?.departmentName ?? "Unassigned",
    },
    {
      key: "designation",
      header: "Designation",
      render: (row) => row.designation,
    },
    {
      key: "joined",
      header: "Joined",
      render: (row) => formatDate(row.dateOfJoining),
    },
    {
      key: "type",
      header: "Type",
      render: (row) => row.employmentType.replace("_", " "),
    },
    {
      key: "status",
      header: "Status",
      render: (row) => (
        <Badge
          variant={
            row.employmentStatus === "ACTIVE"
              ? "success"
              : row.employmentStatus === "ON_LEAVE"
                ? "warning"
                : "danger"
          }
        >
          {row.employmentStatus}
        </Badge>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => (
        <div className="flex flex-wrap items-center gap-1">
          <Button
            aria-label={`View ${row.firstName} ${row.lastName}`}
            onClick={() => setDetailsEmployeeId(row.id)}
            size="sm"
            type="button"
            variant="ghost"
          >
            <Eye className="h-4 w-4" />
            Details
          </Button>
          {canManage ? (
            <>
              <Button
                aria-label={`Edit ${row.firstName} ${row.lastName}`}
                onClick={() => openEditDialog(row)}
                size="sm"
                type="button"
                variant="ghost"
              >
                <Pencil className="h-4 w-4" />
                Edit
              </Button>
              <Button
                aria-label={`Change status for ${row.firstName} ${row.lastName}`}
                onClick={() => setStatusTarget(row)}
                size="sm"
                type="button"
                variant="ghost"
              >
                <ShieldAlert className="h-4 w-4" />
                Status
              </Button>
              {row.employmentStatus !== "INACTIVE" &&
              row.employmentStatus !== "TERMINATED" &&
              row.userId !== currentUser?.id ? (
                <Button
                  aria-label={`Deactivate ${row.firstName} ${row.lastName}`}
                  className="text-danger hover:bg-danger/10 hover:text-danger"
                  onClick={() => {
                    setActionError(null);
                    setDeactivateTarget(row);
                  }}
                  size="sm"
                  type="button"
                  variant="ghost"
                >
                  <UserX className="h-4 w-4" />
                  Deactivate
                </Button>
              ) : null}
            </>
          ) : null}
        </div>
      ),
    },
  ];

  const pageData = employeesQuery.data;
  const rows = pageData?.items ?? [];
  const totalPages = Math.max(1, pageData?.totalPages ?? 1);
  const hasFilters =
    Boolean(deferredSearch.trim()) ||
    departmentFilter !== "ALL" ||
    statusFilter !== "ALL" ||
    typeFilter !== "ALL";

  const pageHeader = (
    <PageHeader
      eyebrow="People"
      title="Employees"
      description="Manage workforce profiles, department assignments, reporting lines, and employment lifecycle."
      actions={
        canManage ? (
          <Button onClick={openCreateDialog} type="button">
            <Plus className="h-4 w-4" />
            Add employee
          </Button>
        ) : undefined
      }
    />
  );

  const filterBar = (
    <div className="flex flex-col gap-3 rounded-2xl border border-border/70 bg-card/80 p-4 shadow-soft xl:flex-row xl:items-center xl:justify-between">
      <SearchInput
        label="Search employees"
        onChange={(event) => {
          setSearchValue(event.target.value);
          setPage(0);
        }}
        placeholder="Search by name, employee code, or email"
        value={searchValue}
      />
      <div className="flex flex-wrap items-center gap-2.5">
        <select
          aria-label="Filter by department"
          className="h-11 rounded-xl border border-border bg-background/80 px-3 text-sm shadow-sm"
          onChange={(event) => {
            setDepartmentFilter(event.target.value);
            setPage(0);
          }}
          value={departmentFilter}
        >
          <option value="ALL">All departments</option>
          {(departmentsQuery.data?.items ?? []).map((dept) => (
            <option key={dept.id} value={dept.id}>
              {dept.departmentName}
            </option>
          ))}
        </select>

        <select
          aria-label="Filter by employment status"
          className="h-11 rounded-xl border border-border bg-background/80 px-3 text-sm shadow-sm"
          onChange={(event) => {
            setStatusFilter(event.target.value as EmploymentStatus | "ALL");
            setPage(0);
          }}
          value={statusFilter}
        >
          <option value="ALL">All statuses</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="ON_LEAVE">ON_LEAVE</option>
          <option value="INACTIVE">INACTIVE</option>
          <option value="TERMINATED">TERMINATED</option>
        </select>

        <select
          aria-label="Filter by employment type"
          className="h-11 rounded-xl border border-border bg-background/80 px-3 text-sm shadow-sm"
          onChange={(event) => {
            setTypeFilter(event.target.value as EmploymentType | "ALL");
            setPage(0);
          }}
          value={typeFilter}
        >
          <option value="ALL">All types</option>
          <option value="FULL_TIME">Full-time</option>
          <option value="PART_TIME">Part-time</option>
          <option value="CONTRACT">Contract</option>
          <option value="INTERN">Intern</option>
        </select>

        <select
          aria-label="Sort employees"
          className="h-11 rounded-xl border border-border bg-background/80 px-3 text-sm shadow-sm"
          onChange={(event) => {
            setSortOption(event.target.value);
            setPage(0);
          }}
          value={sortOption}
        >
          <option value="name:asc">Name (A–Z)</option>
          <option value="name:desc">Name (Z–A)</option>
          <option value="employeeCode:asc">Code (A–Z)</option>
          <option value="dateOfJoining:desc">Newest joined</option>
          <option value="dateOfJoining:asc">Oldest joined</option>
        </select>
      </div>
    </div>
  );

  return (
    <div className="space-y-6">
      {pageHeader}
      {filterBar}

      {actionError ? (
        <div className="flex items-center justify-between gap-4 rounded-2xl border border-danger/40 bg-danger/10 px-4 py-3 text-sm text-danger">
          <span>{actionError}</span>
          <Button onClick={() => setActionError(null)} size="sm" type="button" variant="ghost">
            Dismiss
          </Button>
        </div>
      ) : null}

      {employeesQuery.isLoading ? (
        <div className="rounded-[28px] border border-border/70 bg-card p-6 shadow-soft">
          <div className="space-y-4">
            {Array.from({ length: 5 }).map((_, index) => (
              <div className="grid gap-4 md:grid-cols-5" key={index}>
                <Skeleton className="h-12 md:col-span-2" />
                <Skeleton className="h-12" />
                <Skeleton className="h-12" />
                <Skeleton className="h-12" />
              </div>
            ))}
          </div>
        </div>
      ) : employeesQuery.isError ? (
        <ErrorState
          description="We could not load employee records right now. Please try again."
          onRetry={() => employeesQuery.refetch()}
          title="Employee directory unavailable"
        />
      ) : (
        <>
          <DataGrid
            columns={columns}
            emptyState={
              <EmptyState
                action={
                  hasFilters ? (
                    <Button
                      onClick={() => {
                        setSearchValue("");
                        setDepartmentFilter("ALL");
                        setStatusFilter("ALL");
                        setTypeFilter("ALL");
                        setPage(0);
                      }}
                      type="button"
                      variant="outline"
                    >
                      Clear filters
                    </Button>
                  ) : canManage ? (
                    <Button onClick={openCreateDialog} type="button">
                      <Plus className="h-4 w-4" />
                      Add first employee
                    </Button>
                  ) : undefined
                }
                description={
                  hasFilters
                    ? "Try adjusting your search query or filters."
                    : "Employee records will appear here once teammates are added."
                }
                icon={BriefcaseBusiness}
                title={hasFilters ? "No employees match your filters" : "No employees available"}
              />
            }
            getRowKey={(row) => row.id}
            rows={rows}
          />
          {pageData && pageData.totalElements > 0 ? (
            <Pagination
              onNext={() => setPage((current) => current + 1)}
              onPrevious={() => setPage((current) => Math.max(0, current - 1))}
              page={page + 1}
              totalPages={totalPages}
            />
          ) : null}
        </>
      )}

      {canManage ? (
        <>
          <EmployeeFormDialog
            employee={editingEmployee}
            onOpenChange={setFormOpen}
            open={formOpen}
          />
          <EmployeeStatusDialog
            employee={statusTarget}
            onOpenChange={(open) => {
              if (!open) {
                setStatusTarget(null);
              }
            }}
            open={Boolean(statusTarget)}
          />
          <ConfirmationDialog
            confirmLabel={deactivateMutation.isPending ? "Deactivating..." : "Deactivate"}
            description={
              deactivateTarget
                ? `Deactivate ${deactivateTarget.firstName} ${deactivateTarget.lastName} (${deactivateTarget.employeeCode})? Their status will be set to INACTIVE and sign-in sessions will be revoked without deleting historical records.`
                : ""
            }
            onConfirm={handleConfirmDeactivate}
            onOpenChange={(open) => {
              if (!open) {
                setDeactivateTarget(null);
              }
            }}
            open={Boolean(deactivateTarget)}
            title="Deactivate employee"
          />
        </>
      ) : null}

      <EmployeeDetailsDrawer
        employeeId={detailsEmployeeId}
        onOpenChange={(open) => {
          if (!open) {
            setDetailsEmployeeId(null);
          }
        }}
        open={Boolean(detailsEmployeeId)}
      />
    </div>
  );
}
