import { useDeferredValue, useState } from "react";
import { Building2, Eye, Pencil, Plus, Trash2, UserCheck } from "lucide-react";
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
import { DepartmentDetailsDrawer } from "@/features/departments/components/department-details-drawer";
import { DepartmentFormDialog } from "@/features/departments/components/department-form-dialog";
import { DepartmentHeadDialog } from "@/features/departments/components/department-head-dialog";
import {
  useDeleteDepartmentMutation,
  useDepartmentsQuery,
} from "@/features/departments/hooks/use-departments";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type {
  Department,
  DepartmentSortField,
  DepartmentStatus,
  SortDirection,
} from "@/types/department";

const PAGE_SIZE = 10;

export function DepartmentsPage() {
  const currentUser = useAppSelector(selectCurrentUser);
  const canManage =
    currentUser?.role === "SUPER_ADMIN" || currentUser?.role === "HR_ADMIN";

  const [searchValue, setSearchValue] = useState("");
  const deferredSearch = useDeferredValue(searchValue);
  const [statusFilter, setStatusFilter] = useState<DepartmentStatus | "ALL">("ALL");
  const [sortOption, setSortOption] = useState("departmentName:asc");
  const [page, setPage] = useState(0);

  const [formOpen, setFormOpen] = useState(false);
  const [editingDepartment, setEditingDepartment] = useState<Department | null>(null);
  const [headDepartment, setHeadDepartment] = useState<Department | null>(null);
  const [detailsDepartmentId, setDetailsDepartmentId] = useState<string | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Department | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const [sortBy, sortDir] = sortOption.split(":") as [DepartmentSortField, SortDirection];

  const departmentsQuery = useDepartmentsQuery({
    search: deferredSearch,
    status: statusFilter,
    page,
    size: PAGE_SIZE,
    sortBy,
    sortDir,
  });

  const deleteMutation = useDeleteDepartmentMutation();

  function openCreateDialog() {
    setEditingDepartment(null);
    setFormOpen(true);
  }

  function openEditDialog(department: Department) {
    setEditingDepartment(department);
    setFormOpen(true);
  }

  async function handleConfirmDelete() {
    if (!deleteTarget) {
      return;
    }
    setDeleteError(null);
    try {
      await deleteMutation.mutateAsync(deleteTarget.id);
      toast.success(`Deleted department "${deleteTarget.departmentName}".`);
      if ((departmentsQuery.data?.items.length ?? 0) === 1 && page > 0) {
        setPage((current) => Math.max(0, current - 1));
      }
      setDeleteTarget(null);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to delete department.");
      setDeleteError(parsed.message);
      toast.error(parsed.message);
    }
  }

  const columns: DataGridColumn<Department>[] = [
    {
      key: "name",
      header: "Department",
      render: (row) => (
        <div className="max-w-[260px]">
          <p className="font-medium">{row.departmentName}</p>
          <p className="truncate text-xs text-muted-foreground">
            {row.description || "No description"}
          </p>
        </div>
      ),
    },
    {
      key: "code",
      header: "Code",
      render: (row) => <Badge variant="outline">{row.departmentCode}</Badge>,
    },
    {
      key: "head",
      header: "Department head",
      render: (row) =>
        row.departmentHead ? (
          <div>
            <p className="font-medium">
              {row.departmentHead.firstName} {row.departmentHead.lastName}
            </p>
            <p className="text-xs text-muted-foreground">{row.departmentHead.email}</p>
          </div>
        ) : (
          <span className="text-sm text-muted-foreground">Unassigned</span>
        ),
    },
    {
      key: "employees",
      header: "Employees",
      render: (row) => <span className="font-medium">{row.employeeCount}</span>,
    },
    {
      key: "status",
      header: "Status",
      render: (row) => (
        <Badge variant={row.status === "ACTIVE" ? "success" : "outline"}>{row.status}</Badge>
      ),
    },
    {
      key: "createdAt",
      header: "Created",
      render: (row) => formatDate(row.createdAt),
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => (
        <div className="flex flex-wrap items-center gap-1.5">
          <Button
            aria-label={`View ${row.departmentName}`}
            onClick={() => setDetailsDepartmentId(row.id)}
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
                aria-label={`Edit ${row.departmentName}`}
                onClick={() => openEditDialog(row)}
                size="sm"
                type="button"
                variant="ghost"
              >
                <Pencil className="h-4 w-4" />
                Edit
              </Button>
              <Button
                aria-label={`Assign head for ${row.departmentName}`}
                onClick={() => setHeadDepartment(row)}
                size="sm"
                type="button"
                variant="ghost"
              >
                <UserCheck className="h-4 w-4" />
                Head
              </Button>
              <Button
                aria-label={`Delete ${row.departmentName}`}
                className="text-danger hover:bg-danger/10 hover:text-danger"
                onClick={() => {
                  setDeleteError(null);
                  setDeleteTarget(row);
                }}
                size="sm"
                type="button"
                variant="ghost"
              >
                <Trash2 className="h-4 w-4" />
                Delete
              </Button>
            </>
          ) : null}
        </div>
      ),
    },
  ];

  const pageData = departmentsQuery.data;
  const rows = pageData?.items ?? [];
  const totalPages = Math.max(1, pageData?.totalPages ?? 1);
  const hasFilters = Boolean(deferredSearch.trim()) || statusFilter !== "ALL";

  const header = (
    <PageHeader
      eyebrow="Structure"
      title="Departments"
      description="Manage organizational departments, leadership assignments, and staffing visibility."
      actions={
        canManage ? (
          <Button onClick={openCreateDialog} type="button">
            <Plus className="h-4 w-4" />
            Add department
          </Button>
        ) : undefined
      }
    />
  );

  const filterBar = (
    <div className="flex flex-col gap-3 rounded-2xl border border-border/70 bg-card/80 p-4 shadow-soft md:flex-row md:items-center md:justify-between">
      <SearchInput
        label="Search departments"
        onChange={(event) => {
          setSearchValue(event.target.value);
          setPage(0);
        }}
        placeholder="Search by department name or code"
        value={searchValue}
      />
      <div className="flex flex-wrap items-center gap-3">
        <select
          aria-label="Filter by status"
          className="h-11 rounded-xl border border-border bg-background/80 px-3 text-sm shadow-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          onChange={(event) => {
            setStatusFilter(event.target.value as DepartmentStatus | "ALL");
            setPage(0);
          }}
          value={statusFilter}
        >
          <option value="ALL">All statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="INACTIVE">Inactive</option>
        </select>
        <select
          aria-label="Sort departments"
          className="h-11 rounded-xl border border-border bg-background/80 px-3 text-sm shadow-sm focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
          onChange={(event) => {
            setSortOption(event.target.value);
            setPage(0);
          }}
          value={sortOption}
        >
          <option value="departmentName:asc">Name (A–Z)</option>
          <option value="departmentName:desc">Name (Z–A)</option>
          <option value="createdAt:desc">Newest first</option>
          <option value="createdAt:asc">Oldest first</option>
        </select>
      </div>
    </div>
  );

  return (
    <div className="space-y-6">
      {header}
      {filterBar}

      {deleteError ? (
        <div className="flex items-center justify-between gap-4 rounded-2xl border border-danger/40 bg-danger/10 px-4 py-3 text-sm text-danger">
          <span>{deleteError}</span>
          <Button
            onClick={() => setDeleteError(null)}
            size="sm"
            type="button"
            variant="ghost"
          >
            Dismiss
          </Button>
        </div>
      ) : null}

      {departmentsQuery.isLoading ? (
        <div className="rounded-[28px] border border-border/70 bg-card p-6 shadow-soft">
          <div className="space-y-4">
            {Array.from({ length: 4 }).map((_, index) => (
              <div className="grid gap-4 md:grid-cols-6" key={index}>
                <Skeleton className="h-12 md:col-span-2" />
                <Skeleton className="h-12" />
                <Skeleton className="h-12" />
                <Skeleton className="h-12" />
                <Skeleton className="h-12" />
              </div>
            ))}
          </div>
        </div>
      ) : departmentsQuery.isError ? (
        <ErrorState
          description="We could not load department records right now. Please try again."
          onRetry={() => departmentsQuery.refetch()}
          title="Departments unavailable"
        />
      ) : (
        <>
          <DataGrid
            columns={columns}
            emptyState={
              <EmptyState
                action={
                  canManage && !hasFilters ? (
                    <Button onClick={openCreateDialog} type="button">
                      <Plus className="h-4 w-4" />
                      Create first department
                    </Button>
                  ) : hasFilters ? (
                    <Button
                      onClick={() => {
                        setSearchValue("");
                        setStatusFilter("ALL");
                        setPage(0);
                      }}
                      type="button"
                      variant="outline"
                    >
                      Clear filters
                    </Button>
                  ) : undefined
                }
                description={
                  hasFilters
                    ? "Try adjusting your search query or status filter."
                    : "Create departments to organize reporting lines, leadership, and workforce structure."
                }
                icon={Building2}
                title={hasFilters ? "No departments match your filters" : "No departments yet"}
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
          <DepartmentFormDialog
            department={editingDepartment}
            onOpenChange={setFormOpen}
            open={formOpen}
          />
          <DepartmentHeadDialog
            department={headDepartment}
            onOpenChange={(open) => {
              if (!open) {
                setHeadDepartment(null);
              }
            }}
            open={Boolean(headDepartment)}
          />
          <ConfirmationDialog
            confirmLabel={deleteMutation.isPending ? "Deleting..." : "Delete department"}
            description={
              deleteTarget
                ? `Delete "${deleteTarget.departmentName}" (${deleteTarget.departmentCode})? Departments with assigned employees cannot be deleted.`
                : ""
            }
            onConfirm={handleConfirmDelete}
            onOpenChange={(open) => {
              if (!open) {
                setDeleteTarget(null);
              }
            }}
            open={Boolean(deleteTarget)}
            title="Delete department"
          />
        </>
      ) : null}

      <DepartmentDetailsDrawer
        departmentId={detailsDepartmentId}
        onOpenChange={(open) => {
          if (!open) {
            setDetailsDepartmentId(null);
          }
        }}
        open={Boolean(detailsDepartmentId)}
      />
    </div>
  );
}
