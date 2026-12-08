import { useDeferredValue, useMemo, useState } from "react";
import {
  BadgeCheck,
  CalendarDays,
  Check,
  Eye,
  Pencil,
  Plus,
  Settings2,
  Stamp,
  X,
} from "lucide-react";
import { toast } from "sonner";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { ConfirmationDialog } from "@/components/ui/confirmation-dialog";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { Input } from "@/components/ui/input";
import { PageHeader } from "@/components/ui/page-header";
import { Pagination } from "@/components/ui/pagination";
import { SearchInput } from "@/components/ui/search-input";
import { Skeleton } from "@/components/ui/skeleton";
import { selectCurrentUser } from "@/features/auth/selectors";
import { useDepartmentsQuery } from "@/features/departments/hooks/use-departments";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type {
  LeaveBalance,
  LeaveRequestItem,
  LeaveStatus,
  LeaveType,
} from "@/types/leave";
import {
  useAdminLeaveRequestsQuery,
  useCancelLeaveMutation,
  useLeaveBalancesQuery,
  useLeaveTypesQuery,
  useMyLeaveBalancesQuery,
  useMyLeaveRequestsQuery,
  usePendingLeaveRequestsQuery,
} from "../hooks/use-leave";
import {
  formatDaysCount,
  getLeaveStatusVariant,
  LEAVE_STATUS_OPTIONS,
} from "../lib/leave-format";
import { AdjustBalanceDialog } from "./adjust-balance-dialog";
import { ApplyLeaveDialog } from "./apply-leave-dialog";
import { LeaveDetailsDrawer } from "./leave-details-drawer";
import { LeaveReviewDialog } from "./leave-review-dialog";
import { LeaveTypeDialog } from "./leave-type-dialog";

type LeaveTab = "my" | "pending" | "all" | "admin";

interface LeaveWorkspaceProps {
  initialTab?: LeaveTab;
  eyebrow: string;
  title: string;
  description: string;
}

const PAGE_SIZE = 10;

export function LeaveWorkspace({
  initialTab = "my",
  eyebrow,
  title,
  description,
}: LeaveWorkspaceProps) {
  const currentUser = useAppSelector(selectCurrentUser);
  const role = currentUser?.role;
  const canReview =
    role === "SUPER_ADMIN" || role === "HR_ADMIN" || role === "SENIOR_MANAGER";
  const canAdmin = role === "SUPER_ADMIN" || role === "HR_ADMIN";

  const [activeTab, setActiveTab] = useState<LeaveTab>(initialTab);

  // Dialog & Drawer state
  const [applyOpen, setApplyOpen] = useState(false);
  const [detailsRequest, setDetailsRequest] = useState<LeaveRequestItem | null>(null);
  const [reviewState, setReviewState] = useState<{
    request: LeaveRequestItem;
    mode: "approve" | "reject";
  } | null>(null);
  const [cancelTarget, setCancelTarget] = useState<LeaveRequestItem | null>(null);
  const [typeDialogOpen, setTypeDialogOpen] = useState(false);
  const [editingType, setEditingType] = useState<LeaveType | null>(null);
  const [adjustBalanceTarget, setAdjustBalanceTarget] = useState<LeaveBalance | null>(null);

  // My Leave filters
  const [mySearch, setMySearch] = useState("");
  const deferredMySearch = useDeferredValue(mySearch);
  const [myStatus, setMyStatus] = useState<LeaveStatus | "ALL">("ALL");
  const [myTypeId, setMyTypeId] = useState("ALL");
  const [myStartDate, setMyStartDate] = useState("");
  const [myEndDate, setMyEndDate] = useState("");
  const [myPage, setMyPage] = useState(0);

  // Pending Approvals filters
  const [pendingSearch, setPendingSearch] = useState("");
  const deferredPendingSearch = useDeferredValue(pendingSearch);
  const [pendingDeptId, setPendingDeptId] = useState("ALL");
  const [pendingTypeId, setPendingTypeId] = useState("ALL");
  const [pendingPage, setPendingPage] = useState(0);

  // All / Scoped Requests filters
  const [allSearch, setAllSearch] = useState("");
  const deferredAllSearch = useDeferredValue(allSearch);
  const [allDeptId, setAllDeptId] = useState("ALL");
  const [allTypeId, setAllTypeId] = useState("ALL");
  const [allStatus, setAllStatus] = useState<LeaveStatus | "ALL">("ALL");
  const [allStartDate, setAllStartDate] = useState("");
  const [allEndDate, setAllEndDate] = useState("");
  const [allPage, setAllPage] = useState(0);

  // Balance Admin filters
  const [balSearch, setBalSearch] = useState("");
  const deferredBalSearch = useDeferredValue(balSearch);
  const [balDeptId, setBalDeptId] = useState("ALL");
  const [balTypeId, setBalTypeId] = useState("ALL");
  const [balYear, setBalYear] = useState(new Date().getFullYear());
  const [balPage, setBalPage] = useState(0);

  // Queries
  const activeTypesQuery = useLeaveTypesQuery(false);
  const allTypesQuery = useLeaveTypesQuery(true);
  const myBalancesQuery = useMyLeaveBalancesQuery();
  const myRequestsQuery = useMyLeaveRequestsQuery({
    search: deferredMySearch,
    status: myStatus,
    leaveTypeId: myTypeId,
    startDate: myStartDate || undefined,
    endDate: myEndDate || undefined,
    page: myPage,
    size: PAGE_SIZE,
  });

  const departmentsQuery = useDepartmentsQuery({
    page: 0,
    size: 100,
    sortBy: "departmentName",
    sortDir: "asc",
    status: "ALL",
  });

  const pendingQuery = usePendingLeaveRequestsQuery(
    {
      search: deferredPendingSearch,
      departmentId: pendingDeptId,
      leaveTypeId: pendingTypeId,
      page: pendingPage,
      size: PAGE_SIZE,
    },
    canReview && activeTab === "pending",
  );

  const allRequestsQuery = useAdminLeaveRequestsQuery(
    {
      search: deferredAllSearch,
      departmentId: allDeptId,
      leaveTypeId: allTypeId,
      status: allStatus,
      startDate: allStartDate || undefined,
      endDate: allEndDate || undefined,
      page: allPage,
      size: PAGE_SIZE,
    },
    canReview && activeTab === "all",
  );

  const balancesAdminQuery = useLeaveBalancesQuery(
    {
      search: deferredBalSearch,
      departmentId: balDeptId,
      leaveTypeId: balTypeId,
      year: balYear,
      page: balPage,
      size: PAGE_SIZE,
    },
    canAdmin && activeTab === "admin",
  );

  const cancelMutation = useCancelLeaveMutation();

  async function handleConfirmCancel() {
    if (!cancelTarget) {
      return;
    }
    try {
      await cancelMutation.mutateAsync({ id: cancelTarget.id });
      toast.success("Leave request cancelled.");
      setCancelTarget(null);
    } catch (error) {
      const parsed = extractApiError(error, "Unable to cancel leave request.");
      toast.error(parsed.message);
    }
  }

  const myStats = useMemo(() => {
    const rows = myRequestsQuery.data?.items ?? [];
    const todayIso = new Date().toISOString().slice(0, 10);
    return {
      pending: rows.filter((r) => r.status === "PENDING").length,
      approved: rows.filter((r) => r.status === "APPROVED").length,
      rejected: rows.filter((r) => r.status === "REJECTED").length,
      upcoming: rows.filter((r) => r.status === "APPROVED" && r.endDate >= todayIso).length,
    };
  }, [myRequestsQuery.data]);

  const myColumns: DataGridColumn<LeaveRequestItem>[] = [
    {
      key: "type",
      header: "Leave type",
      render: (row) => (
        <div>
          <p className="font-semibold text-foreground">{row.leaveTypeName}</p>
          <p className="text-xs text-muted-foreground">{row.leaveTypeCode}</p>
        </div>
      ),
    },
    {
      key: "dates",
      header: "Dates",
      render: (row) => (
        <span className="text-sm text-foreground">
          {formatDate(row.startDate)}
          {row.endDate !== row.startDate ? ` – ${formatDate(row.endDate)}` : ""}
        </span>
      ),
    },
    {
      key: "days",
      header: "Days",
      render: (row) => (
        <span className="font-medium text-foreground">
          {formatDaysCount(row.totalDays)}
          {row.halfDay ? " (Half)" : ""}
        </span>
      ),
    },
    {
      key: "applied",
      header: "Applied",
      render: (row) => <span className="text-xs text-muted-foreground">{formatDate(row.createdAt)}</span>,
    },
    {
      key: "status",
      header: "Status",
      render: (row) => (
        <Badge variant={getLeaveStatusVariant(row.status)}>{row.status}</Badge>
      ),
    },
    {
      key: "comments",
      header: "Reviewer comments",
      render: (row) => (
        <span className="line-clamp-1 max-w-[200px] text-xs text-muted-foreground">
          {row.reviewerComments || "—"}
        </span>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => (
        <div className="flex items-center gap-2">
          <Button size="sm" variant="outline" onClick={() => setDetailsRequest(row)}>
            <Eye className="mr-1.5 h-3.5 w-3.5" />
            Details
          </Button>
          {row.status === "PENDING" || row.status === "APPROVED" ? (
            <Button size="sm" variant="danger" onClick={() => setCancelTarget(row)}>
              Cancel
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  const reviewColumns: DataGridColumn<LeaveRequestItem>[] = [
    {
      key: "employee",
      header: "Employee",
      render: (row) => (
        <div>
          <p className="font-semibold text-foreground">{row.employeeName}</p>
          <p className="text-xs text-muted-foreground">{row.employeeCode}</p>
        </div>
      ),
    },
    {
      key: "department",
      header: "Department",
      render: (row) => <span>{row.departmentName ?? "Unassigned"}</span>,
    },
    {
      key: "type",
      header: "Type",
      render: (row) => <Badge variant="outline">{row.leaveTypeName}</Badge>,
    },
    {
      key: "range",
      header: "Date range",
      render: (row) => (
        <span className="text-sm">
          {formatDate(row.startDate)}
          {row.endDate !== row.startDate ? ` – ${formatDate(row.endDate)}` : ""}
        </span>
      ),
    },
    {
      key: "days",
      header: "Days",
      render: (row) => <span className="font-semibold">{formatDaysCount(row.totalDays)}</span>,
    },
    {
      key: "reason",
      header: "Reason",
      render: (row) => (
        <span className="line-clamp-1 max-w-[180px] text-xs text-muted-foreground">
          {row.reason}
        </span>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (row) => <Badge variant={getLeaveStatusVariant(row.status)}>{row.status}</Badge>,
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => {
        const isSelf = currentUser?.employeeId === row.employeeCode;
        return (
          <div className="flex flex-wrap items-center gap-1.5">
            <Button size="sm" variant="outline" onClick={() => setDetailsRequest(row)}>
              <Eye className="mr-1 h-3.5 w-3.5" />
              Details
            </Button>
            {row.status === "PENDING" && !isSelf ? (
              <>
                <Button
                  size="sm"
                  onClick={() => setReviewState({ request: row, mode: "approve" })}
                >
                  <Check className="mr-1 h-3.5 w-3.5" />
                  Approve
                </Button>
                <Button
                  size="sm"
                  variant="danger"
                  onClick={() => setReviewState({ request: row, mode: "reject" })}
                >
                  <X className="mr-1 h-3.5 w-3.5" />
                  Reject
                </Button>
              </>
            ) : null}
          </div>
        );
      },
    },
  ];

  const balanceColumns: DataGridColumn<LeaveBalance>[] = [
    {
      key: "employee",
      header: "Employee",
      render: (row) => (
        <div>
          <p className="font-semibold text-foreground">{row.employeeName}</p>
          <p className="text-xs text-muted-foreground">
            {row.employeeCode} • {row.departmentName ?? "Unassigned"}
          </p>
        </div>
      ),
    },
    {
      key: "type",
      header: "Leave type",
      render: (row) => (
        <Badge variant="outline">
          {row.leaveTypeName} ({row.leaveTypeCode})
        </Badge>
      ),
    },
    {
      key: "allocated",
      header: "Allocated",
      render: (row) => <span className="font-medium">{row.allocatedDays}</span>,
    },
    {
      key: "used",
      header: "Used",
      render: (row) => <span className="font-medium">{row.usedDays}</span>,
    },
    {
      key: "pending",
      header: "Pending",
      render: (row) => <span className="text-warning">{row.pendingDays}</span>,
    },
    {
      key: "remaining",
      header: "Remaining",
      render: (row) => <span className="font-bold text-success">{row.remainingDays}</span>,
    },
    {
      key: "audit",
      header: "Last audit",
      render: (row) => (
        <span className="line-clamp-1 max-w-[180px] text-xs text-muted-foreground">
          {row.lastAdjustmentReason || "—"}
        </span>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => (
        <Button size="sm" variant="outline" onClick={() => setAdjustBalanceTarget(row)}>
          <Pencil className="mr-1.5 h-3.5 w-3.5" />
          Adjust
        </Button>
      ),
    },
  ];

  const leaveTypesList = activeTypesQuery.data ?? [];

  return (
    <div className="space-y-6">
      <PageHeader
        actions={
          <Button onClick={() => setApplyOpen(true)}>
            <Plus className="mr-2 h-4 w-4" />
            Apply for leave
          </Button>
        }
        description={description}
        eyebrow={eyebrow}
        title={title}
      />

      {canReview ? (
        <div className="flex flex-wrap gap-2 border-b border-border pb-3">
          <Button
            variant={activeTab === "my" ? "primary" : "outline"}
            onClick={() => setActiveTab("my")}
          >
            <CalendarDays className="mr-2 h-4 w-4" />
            My leave & balances
          </Button>
          <Button
            variant={activeTab === "pending" ? "primary" : "outline"}
            onClick={() => setActiveTab("pending")}
          >
            <Stamp className="mr-2 h-4 w-4" />
            Pending approvals
          </Button>
          <Button
            variant={activeTab === "all" ? "primary" : "outline"}
            onClick={() => setActiveTab("all")}
          >
            <BadgeCheck className="mr-2 h-4 w-4" />
            {canAdmin ? "All requests" : "Team requests"}
          </Button>
          {canAdmin ? (
            <Button
              variant={activeTab === "admin" ? "primary" : "outline"}
              onClick={() => setActiveTab("admin")}
            >
              <Settings2 className="mr-2 h-4 w-4" />
              Types & balances
            </Button>
          ) : null}
        </div>
      ) : null}

      {activeTab === "my" ? (
        <div className="space-y-6">
          {/* Request status summary */}
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <Card className="p-4">
              <p className="text-xs uppercase tracking-wide text-muted-foreground">Pending</p>
              <p className="mt-2 text-2xl font-bold text-warning">{myStats.pending}</p>
            </Card>
            <Card className="p-4">
              <p className="text-xs uppercase tracking-wide text-muted-foreground">Approved</p>
              <p className="mt-2 text-2xl font-bold text-success">{myStats.approved}</p>
            </Card>
            <Card className="p-4">
              <p className="text-xs uppercase tracking-wide text-muted-foreground">Rejected</p>
              <p className="mt-2 text-2xl font-bold text-danger">{myStats.rejected}</p>
            </Card>
            <Card className="p-4">
              <p className="text-xs uppercase tracking-wide text-muted-foreground">
                Upcoming approved
              </p>
              <p className="mt-2 text-2xl font-bold text-primary">{myStats.upcoming}</p>
            </Card>
          </div>

          {/* Leave balances by type */}
          <div>
            <h2 className="mb-3 text-lg font-bold text-foreground">My leave balances</h2>
            {myBalancesQuery.isLoading ? (
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <Skeleton className="h-28 w-full" />
                <Skeleton className="h-28 w-full" />
              </div>
            ) : myBalancesQuery.isError ? (
              <ErrorState
                description={extractApiError(myBalancesQuery.error, "Unable to load leave balances.").message}
                title="Leave balances unavailable"
                onRetry={() => myBalancesQuery.refetch()}
              />
            ) : (
              <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                {(myBalancesQuery.data ?? []).map((bal) => (
                  <Card className="p-4" key={bal.id}>
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-foreground">{bal.leaveTypeName}</span>
                      <Badge variant="outline">{bal.leaveTypeCode}</Badge>
                    </div>
                    <p className="mt-3 text-2xl font-bold text-primary">
                      {formatDaysCount(bal.availableDays)}
                    </p>
                    <p className="text-xs text-muted-foreground">Available to apply</p>
                    <div className="mt-3 flex justify-between border-t border-border pt-2 text-xs text-muted-foreground">
                      <span>Allocated: {bal.allocatedDays}</span>
                      <span>Used: {bal.usedDays}</span>
                      <span>Pending: {bal.pendingDays}</span>
                    </div>
                  </Card>
                ))}
              </div>
            )}
          </div>

          {/* My Leave History */}
          <Card className="p-5">
            <div className="mb-4 grid gap-3 lg:grid-cols-6">
              <div className="lg:col-span-2">
                <SearchInput
                  placeholder="Search leave history..."
                  value={mySearch}
                  onChange={(event) => {
                    setMySearch(event.target.value);
                    setMyPage(0);
                  }}
                />
              </div>
              <select
                aria-label="Filter by leave type"
                className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
                value={myTypeId}
                onChange={(event) => {
                  setMyTypeId(event.target.value);
                  setMyPage(0);
                }}
              >
                <option value="ALL">All leave types</option>
                {leaveTypesList.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.name}
                  </option>
                ))}
              </select>
              <select
                aria-label="Filter by status"
                className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
                value={myStatus}
                onChange={(event) => {
                  setMyStatus(event.target.value as LeaveStatus | "ALL");
                  setMyPage(0);
                }}
              >
                <option value="ALL">All statuses</option>
                {LEAVE_STATUS_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
              <Input
                aria-label="Start date"
                type="date"
                value={myStartDate}
                onChange={(event) => {
                  setMyStartDate(event.target.value);
                  setMyPage(0);
                }}
              />
              <div className="flex gap-2">
                <Input
                  aria-label="End date"
                  type="date"
                  value={myEndDate}
                  onChange={(event) => {
                    setMyEndDate(event.target.value);
                    setMyPage(0);
                  }}
                />
                <Button
                  variant="outline"
                  onClick={() => {
                    setMySearch("");
                    setMyTypeId("ALL");
                    setMyStatus("ALL");
                    setMyStartDate("");
                    setMyEndDate("");
                    setMyPage(0);
                  }}
                >
                  Reset
                </Button>
              </div>
            </div>

            {myRequestsQuery.isLoading ? (
              <div className="space-y-3">
                <Skeleton className="h-10 w-full" />
                <Skeleton className="h-10 w-full" />
              </div>
            ) : myRequestsQuery.isError ? (
              <ErrorState
                description={extractApiError(myRequestsQuery.error, "Unable to load leave history.").message}
                title="Leave history unavailable"
                onRetry={() => myRequestsQuery.refetch()}
              />
            ) : myRequestsQuery.data ? (
              <>
                <DataGrid
                  columns={myColumns}
                  emptyState={
                    <EmptyState
                      description="No leave requests found matching your criteria."
                      icon={CalendarDays}
                      title="No leave requests"
                    />
                  }
                  getRowKey={(row) => row.id}
                  rows={myRequestsQuery.data.items}
                />
                <div className="mt-4">
                  <Pagination
                    page={myRequestsQuery.data.page + 1}
                    totalPages={Math.max(myRequestsQuery.data.totalPages, 1)}
                    onNext={() => setMyPage((p) => p + 1)}
                    onPrevious={() => setMyPage((p) => Math.max(0, p - 1))}
                  />
                </div>
              </>
            ) : null}
          </Card>
        </div>
      ) : null}

      {activeTab === "pending" && canReview ? (
        <Card className="p-5">
          <div className="mb-4 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
            <SearchInput
              placeholder="Search employee name or code..."
              value={pendingSearch}
              onChange={(event) => {
                setPendingSearch(event.target.value);
                setPendingPage(0);
              }}
            />
            <select
              aria-label="Filter pending by department"
              className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
              value={pendingDeptId}
              onChange={(event) => {
                setPendingDeptId(event.target.value);
                setPendingPage(0);
              }}
            >
              <option value="ALL">All departments</option>
              {(departmentsQuery.data?.items ?? []).map((dept) => (
                <option key={dept.id} value={dept.id}>
                  {dept.departmentName}
                </option>
              ))}
            </select>
            <select
              aria-label="Filter pending by leave type"
              className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
              value={pendingTypeId}
              onChange={(event) => {
                setPendingTypeId(event.target.value);
                setPendingPage(0);
              }}
            >
              <option value="ALL">All leave types</option>
              {leaveTypesList.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name}
                </option>
              ))}
            </select>
            <Button
              variant="outline"
              onClick={() => {
                setPendingSearch("");
                setPendingDeptId("ALL");
                setPendingTypeId("ALL");
                setPendingPage(0);
              }}
            >
              Reset
            </Button>
          </div>

          {pendingQuery.isLoading ? (
            <Skeleton className="h-32 w-full" />
          ) : pendingQuery.isError ? (
            <ErrorState
              description={extractApiError(pendingQuery.error, "Unable to load pending approvals.").message}
              title="Pending approvals unavailable"
              onRetry={() => pendingQuery.refetch()}
            />
          ) : pendingQuery.data ? (
            <>
              <DataGrid
                columns={reviewColumns}
                emptyState={
                  <EmptyState
                    description="No pending leave requests await your review."
                    icon={Stamp}
                    title="Approval queue clear"
                  />
                }
                getRowKey={(row) => row.id}
                rows={pendingQuery.data.items}
              />
              <div className="mt-4">
                <Pagination
                  page={pendingQuery.data.page + 1}
                  totalPages={Math.max(pendingQuery.data.totalPages, 1)}
                  onNext={() => setPendingPage((p) => p + 1)}
                  onPrevious={() => setPendingPage((p) => Math.max(0, p - 1))}
                />
              </div>
            </>
          ) : null}
        </Card>
      ) : null}

      {activeTab === "all" && canReview ? (
        <Card className="p-5">
          <div className="mb-4 grid gap-3 lg:grid-cols-6">
            <SearchInput
              placeholder="Search employee..."
              value={allSearch}
              onChange={(event) => {
                setAllSearch(event.target.value);
                setAllPage(0);
              }}
            />
            <select
              aria-label="Filter all requests by department"
              className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
              value={allDeptId}
              onChange={(event) => {
                setAllDeptId(event.target.value);
                setAllPage(0);
              }}
            >
              <option value="ALL">All departments</option>
              {(departmentsQuery.data?.items ?? []).map((dept) => (
                <option key={dept.id} value={dept.id}>
                  {dept.departmentName}
                </option>
              ))}
            </select>
            <select
              aria-label="Filter all requests by leave type"
              className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
              value={allTypeId}
              onChange={(event) => {
                setAllTypeId(event.target.value);
                setAllPage(0);
              }}
            >
              <option value="ALL">All leave types</option>
              {leaveTypesList.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.name}
                </option>
              ))}
            </select>
            <select
              aria-label="Filter all requests by status"
              className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
              value={allStatus}
              onChange={(event) => {
                setAllStatus(event.target.value as LeaveStatus | "ALL");
                setAllPage(0);
              }}
            >
              <option value="ALL">All statuses</option>
              {LEAVE_STATUS_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
            <Input
              aria-label="Filter from date"
              type="date"
              value={allStartDate}
              onChange={(event) => {
                setAllStartDate(event.target.value);
                setAllPage(0);
              }}
            />
            <div className="flex gap-2">
              <Input
                aria-label="Filter to date"
                type="date"
                value={allEndDate}
                onChange={(event) => {
                  setAllEndDate(event.target.value);
                  setAllPage(0);
                }}
              />
              <Button
                variant="outline"
                onClick={() => {
                  setAllSearch("");
                  setAllDeptId("ALL");
                  setAllTypeId("ALL");
                  setAllStatus("ALL");
                  setAllStartDate("");
                  setAllEndDate("");
                  setAllPage(0);
                }}
              >
                Reset
              </Button>
            </div>
          </div>

          {allRequestsQuery.isLoading ? (
            <Skeleton className="h-32 w-full" />
          ) : allRequestsQuery.isError ? (
            <ErrorState
              description={extractApiError(allRequestsQuery.error, "Unable to load leave requests.").message}
              title="Leave requests unavailable"
              onRetry={() => allRequestsQuery.refetch()}
            />
          ) : allRequestsQuery.data ? (
            <>
              <DataGrid
                columns={reviewColumns}
                emptyState={
                  <EmptyState
                    description="No leave requests match the selected filters."
                    icon={BadgeCheck}
                    title="No matching leave requests"
                  />
                }
                getRowKey={(row) => row.id}
                rows={allRequestsQuery.data.items}
              />
              <div className="mt-4">
                <Pagination
                  page={allRequestsQuery.data.page + 1}
                  totalPages={Math.max(allRequestsQuery.data.totalPages, 1)}
                  onNext={() => setAllPage((p) => p + 1)}
                  onPrevious={() => setAllPage((p) => Math.max(0, p - 1))}
                />
              </div>
            </>
          ) : null}
        </Card>
      ) : null}

      {activeTab === "admin" && canAdmin ? (
        <div className="space-y-6">
          {/* Leave Types */}
          <Card className="p-5">
            <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="text-lg font-bold text-foreground">Leave types</h2>
                <p className="text-xs text-muted-foreground">
                  Manage organization leave categories, annual allowances, and half-day rules.
                </p>
              </div>
              <Button
                size="sm"
                onClick={() => {
                  setEditingType(null);
                  setTypeDialogOpen(true);
                }}
              >
                <Plus className="mr-1.5 h-4 w-4" />
                Add leave type
              </Button>
            </div>

            {allTypesQuery.isLoading ? (
              <Skeleton className="h-24 w-full" />
            ) : (
              <div className="grid gap-3 md:grid-cols-2">
                {(allTypesQuery.data ?? []).map((type) => (
                  <div
                    className="flex items-start justify-between gap-3 rounded-xl border border-border p-4"
                    key={type.id}
                  >
                    <div className="space-y-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-semibold text-foreground">{type.name}</span>
                        <Badge variant="outline">{type.code}</Badge>
                        <Badge variant={type.active ? "success" : "danger"}>
                          {type.active ? "ACTIVE" : "INACTIVE"}
                        </Badge>
                      </div>
                      <p className="text-xs text-muted-foreground">
                        {type.defaultAnnualAllowance} days/yr •{" "}
                        {type.paid ? "Paid" : "Unpaid"} •{" "}
                        {type.halfDayAllowed ? "Half-day enabled" : "Full-day only"}
                        {type.maximumConsecutiveDays
                          ? ` • Max ${type.maximumConsecutiveDays} consecutive`
                          : ""}
                      </p>
                    </div>
                    <Button
                      size="sm"
                      variant="outline"
                      onClick={() => {
                        setEditingType(type);
                        setTypeDialogOpen(true);
                      }}
                    >
                      <Pencil className="mr-1 h-3.5 w-3.5" />
                      Edit
                    </Button>
                  </div>
                ))}
              </div>
            )}
          </Card>

          {/* Leave Balances Administration */}
          <Card className="p-5">
            <div className="mb-4 flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
              <div>
                <h2 className="text-lg font-bold text-foreground">Employee leave balances</h2>
                <p className="text-xs text-muted-foreground">
                  Review and apply audited balance adjustments across departments and years.
                </p>
              </div>
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                <SearchInput
                  placeholder="Search employee..."
                  value={balSearch}
                  onChange={(event) => {
                    setBalSearch(event.target.value);
                    setBalPage(0);
                  }}
                />
                <select
                  aria-label="Filter balances by department"
                  className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
                  value={balDeptId}
                  onChange={(event) => {
                    setBalDeptId(event.target.value);
                    setBalPage(0);
                  }}
                >
                  <option value="ALL">All departments</option>
                  {(departmentsQuery.data?.items ?? []).map((dept) => (
                    <option key={dept.id} value={dept.id}>
                      {dept.departmentName}
                    </option>
                  ))}
                </select>
                <select
                  aria-label="Filter balances by leave type"
                  className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none"
                  value={balTypeId}
                  onChange={(event) => {
                    setBalTypeId(event.target.value);
                    setBalPage(0);
                  }}
                >
                  <option value="ALL">All leave types</option>
                  {leaveTypesList.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.name}
                    </option>
                  ))}
                </select>
                <Input
                  aria-label="Filter balances by year"
                  type="number"
                  value={balYear}
                  onChange={(event) => {
                    setBalYear(Number(event.target.value) || new Date().getFullYear());
                    setBalPage(0);
                  }}
                />
              </div>
            </div>

            {balancesAdminQuery.isLoading ? (
              <Skeleton className="h-32 w-full" />
            ) : balancesAdminQuery.isError ? (
              <ErrorState
                description={extractApiError(balancesAdminQuery.error, "Unable to load leave balances.").message}
                title="Leave balances unavailable"
                onRetry={() => balancesAdminQuery.refetch()}
              />
            ) : balancesAdminQuery.data ? (
              <>
                <DataGrid
                  columns={balanceColumns}
                  emptyState={
                    <EmptyState
                      description="No leave balance entries found for the selected filters."
                      icon={Settings2}
                      title="No balance records"
                    />
                  }
                  getRowKey={(row) => row.id}
                  rows={balancesAdminQuery.data.items}
                />
                <div className="mt-4">
                  <Pagination
                    page={balancesAdminQuery.data.page + 1}
                    totalPages={Math.max(balancesAdminQuery.data.totalPages, 1)}
                    onNext={() => setBalPage((p) => p + 1)}
                    onPrevious={() => setBalPage((p) => Math.max(0, p - 1))}
                  />
                </div>
              </>
            ) : null}
          </Card>
        </div>
      ) : null}

      <ApplyLeaveDialog
        balances={myBalancesQuery.data ?? []}
        leaveTypes={leaveTypesList}
        open={applyOpen}
        onOpenChange={setApplyOpen}
      />

      <LeaveDetailsDrawer
        open={Boolean(detailsRequest)}
        onOpenChange={(open) => {
          if (!open) {
            setDetailsRequest(null);
          }
        }}
        request={detailsRequest}
      />

      <LeaveReviewDialog
        mode={reviewState?.mode ?? "approve"}
        open={Boolean(reviewState)}
        onOpenChange={(open) => {
          if (!open) {
            setReviewState(null);
          }
        }}
        request={reviewState?.request ?? null}
      />

      <LeaveTypeDialog
        leaveType={editingType}
        open={typeDialogOpen}
        onOpenChange={setTypeDialogOpen}
      />

      <AdjustBalanceDialog
        balance={adjustBalanceTarget}
        open={Boolean(adjustBalanceTarget)}
        onOpenChange={(open) => {
          if (!open) {
            setAdjustBalanceTarget(null);
          }
        }}
      />

      <ConfirmationDialog
        cancelLabel="Keep request"
        confirmLabel="Confirm cancellation"
        description={
          cancelTarget
            ? `Cancel your ${cancelTarget.leaveTypeName} request (${formatDate(cancelTarget.startDate)} – ${formatDate(cancelTarget.endDate)})? Any reserved or used balance will be restored.`
            : "Cancel this leave request?"
        }
        open={Boolean(cancelTarget)}
        onConfirm={handleConfirmCancel}
        onOpenChange={(open) => {
          if (!open) {
            setCancelTarget(null);
          }
        }}
        title="Cancel leave request"
      />
    </div>
  );
}
