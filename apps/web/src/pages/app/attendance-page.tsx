import { useDeferredValue, useMemo, useState } from "react";
import {
  BarChart3,
  CalendarClock,
  ClipboardCheck,
  Clock,
  Eye,
  LogIn,
  LogOut,
  Pencil,
  SlidersHorizontal,
  Users,
} from "lucide-react";
import { toast } from "sonner";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import { EmptyState } from "@/components/ui/empty-state";
import { ErrorState } from "@/components/ui/error-state";
import { Input } from "@/components/ui/input";
import { Loader } from "@/components/ui/loader";
import { PageHeader } from "@/components/ui/page-header";
import { Pagination } from "@/components/ui/pagination";
import { SearchInput } from "@/components/ui/search-input";
import { Skeleton } from "@/components/ui/skeleton";
import { selectCurrentUser } from "@/features/auth/selectors";
import { AttendanceCorrectionDialog } from "@/features/attendance/components/attendance-correction-dialog";
import { AttendanceDetailsDrawer } from "@/features/attendance/components/attendance-details-drawer";
import { AttendancePolicyDialog } from "@/features/attendance/components/attendance-policy-dialog";
import { AttendanceSummaryCards } from "@/features/attendance/components/attendance-summary-cards";
import {
  useAdminAttendanceQuery,
  useAttendancePolicyQuery,
  useAttendanceReportsQuery,
  useAttendanceSummaryQuery,
  useCheckInMutation,
  useCheckOutMutation,
  useMyAttendanceHistoryQuery,
  useTodayAttendanceQuery,
} from "@/features/attendance/hooks/use-attendance";
import {
  ATTENDANCE_STATUS_OPTIONS,
  formatAttendanceStatusLabel,
  formatMinutesDuration,
  formatTimeInZone,
  getAttendanceStatusVariant,
} from "@/features/attendance/lib/attendance-format";
import { useDepartmentsQuery } from "@/features/departments/hooks/use-departments";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDate } from "@/lib/utils";
import type {
  AttendanceRecord,
  AttendanceReportRow,
  AttendanceStatus,
} from "@/types/attendance";

type AttendanceTab = "my" | "manage" | "reports";

const PAGE_SIZE = 10;

export function AttendancePage() {
  const currentUser = useAppSelector(selectCurrentUser);
  const role = currentUser?.role;
  const canViewTeam =
    role === "SUPER_ADMIN" || role === "HR_ADMIN" || role === "SENIOR_MANAGER";
  const canManage = role === "SUPER_ADMIN" || role === "HR_ADMIN";

  const [activeTab, setActiveTab] = useState<AttendanceTab>("my");

  // Shared dialogs/drawer state
  const [detailsRecord, setDetailsRecord] = useState<AttendanceRecord | null>(null);
  const [correctionRecord, setCorrectionRecord] = useState<AttendanceRecord | null>(null);
  const [policyOpen, setPolicyOpen] = useState(false);

  // My Attendance state
  const [todayRemarks, setTodayRemarks] = useState("");
  const [actionError, setActionError] = useState<string | null>(null);
  const [myMonth, setMyMonth] = useState("");
  const [myStartDate, setMyStartDate] = useState("");
  const [myEndDate, setMyEndDate] = useState("");
  const [myStatus, setMyStatus] = useState<AttendanceStatus | "ALL">("ALL");
  const [myPage, setMyPage] = useState(0);

  // Manage Attendance state
  const [adminSearch, setAdminSearch] = useState("");
  const deferredAdminSearch = useDeferredValue(adminSearch);
  const [adminDepartmentId, setAdminDepartmentId] = useState("ALL");
  const [adminStartDate, setAdminStartDate] = useState("");
  const [adminEndDate, setAdminEndDate] = useState("");
  const [adminStatus, setAdminStatus] = useState<AttendanceStatus | "ALL">("ALL");
  const [adminPage, setAdminPage] = useState(0);

  // Reports state
  const [reportSearch, setReportSearch] = useState("");
  const deferredReportSearch = useDeferredValue(reportSearch);
  const [reportDepartmentId, setReportDepartmentId] = useState("ALL");
  const [reportStartDate, setReportStartDate] = useState("");
  const [reportEndDate, setReportEndDate] = useState("");
  const [reportPage, setReportPage] = useState(0);

  const parsedMyMonth = useMemo(() => {
    if (!myMonth || !myMonth.includes("-")) {
      return { year: undefined, month: undefined };
    }
    const [y, m] = myMonth.split("-");
    return { year: Number(y), month: Number(m) };
  }, [myMonth]);

  const policyQuery = useAttendancePolicyQuery();
  const todayQuery = useTodayAttendanceQuery();
  const timezone = todayQuery.data?.timezone ?? policyQuery.data?.timezone ?? "Asia/Kolkata";
  const policy = todayQuery.data?.policy ?? policyQuery.data ?? null;

  const mySummaryQuery = useAttendanceSummaryQuery({
    startDate: myStartDate || undefined,
    endDate: myEndDate || undefined,
    year: myStartDate || myEndDate ? undefined : parsedMyMonth.year,
    month: myStartDate || myEndDate ? undefined : parsedMyMonth.month,
  });

  const myHistoryQuery = useMyAttendanceHistoryQuery({
    startDate: myStartDate || undefined,
    endDate: myEndDate || undefined,
    year: myStartDate || myEndDate ? undefined : parsedMyMonth.year,
    month: myStartDate || myEndDate ? undefined : parsedMyMonth.month,
    status: myStatus,
    page: myPage,
    size: PAGE_SIZE,
    sortBy: "attendanceDate",
    sortDir: "desc",
  });

  const departmentsQuery = useDepartmentsQuery({
    page: 0,
    size: 100,
    sortBy: "departmentName",
    sortDir: "asc",
    status: "ALL",
  });

  const adminAttendanceQuery = useAdminAttendanceQuery(
    {
      search: deferredAdminSearch,
      departmentId: adminDepartmentId,
      startDate: adminStartDate || undefined,
      endDate: adminEndDate || undefined,
      status: adminStatus,
      page: adminPage,
      size: PAGE_SIZE,
      sortBy: "attendanceDate",
      sortDir: "desc",
    },
    canViewTeam && activeTab === "manage",
  );

  const reportsQuery = useAttendanceReportsQuery(
    {
      search: deferredReportSearch,
      departmentId: reportDepartmentId,
      startDate: reportStartDate || undefined,
      endDate: reportEndDate || undefined,
      page: reportPage,
      size: PAGE_SIZE,
    },
    canViewTeam && activeTab === "reports",
  );

  const checkInMutation = useCheckInMutation();
  const checkOutMutation = useCheckOutMutation();

  async function handleCheckIn() {
    setActionError(null);
    try {
      const saved = await checkInMutation.mutateAsync(todayRemarks);
      setTodayRemarks("");
      toast.success(
        saved.status === "LATE"
          ? `Checked in (Late by ${saved.lateMinutes}m).`
          : "Checked in successfully.",
      );
    } catch (error) {
      const parsed = extractApiError(error, "Unable to complete check-in.");
      setActionError(parsed.message);
      toast.error(parsed.message);
    }
  }

  async function handleCheckOut() {
    setActionError(null);
    try {
      const saved = await checkOutMutation.mutateAsync(todayRemarks);
      setTodayRemarks("");
      toast.success(
        `Checked out. Total worked: ${formatMinutesDuration(saved.totalWorkingMinutes)}.`,
      );
    } catch (error) {
      const parsed = extractApiError(error, "Unable to complete check-out.");
      setActionError(parsed.message);
      toast.error(parsed.message);
    }
  }

  const today = todayQuery.data;
  const todayRecord = today?.record ?? null;
  const isActionPending = checkInMutation.isPending || checkOutMutation.isPending;

  const myHistoryColumns: DataGridColumn<AttendanceRecord>[] = [
    {
      key: "date",
      header: "Date",
      render: (row) => (
        <span className="font-semibold text-foreground">{formatDate(row.attendanceDate)}</span>
      ),
    },
    {
      key: "checkIn",
      header: "Check-in",
      render: (row) => (
        <div className="space-y-0.5">
          <span className="text-sm text-foreground">
            {formatTimeInZone(row.checkInTime, timezone)}
          </span>
          {row.lateMinutes > 0 ? (
            <p className="text-xs font-medium text-warning">+{row.lateMinutes}m late</p>
          ) : null}
        </div>
      ),
    },
    {
      key: "checkOut",
      header: "Check-out",
      render: (row) => (
        <div className="space-y-0.5">
          <span className="text-sm text-foreground">
            {formatTimeInZone(row.checkOutTime, timezone)}
          </span>
          {row.earlyDepartureMinutes > 0 ? (
            <p className="text-xs text-muted-foreground">-{row.earlyDepartureMinutes}m early</p>
          ) : null}
        </div>
      ),
    },
    {
      key: "hours",
      header: "Working hours",
      render: (row) => (
        <span className="font-medium text-foreground">
          {formatMinutesDuration(row.totalWorkingMinutes)}
        </span>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (row) => (
        <div className="flex flex-wrap items-center gap-1.5">
          <Badge variant={getAttendanceStatusVariant(row.status)}>
            {formatAttendanceStatusLabel(row.status)}
          </Badge>
          {row.manuallyCorrected ? <Badge variant="outline">Adjusted</Badge> : null}
        </div>
      ),
    },
    {
      key: "remarks",
      header: "Remarks",
      render: (row) => (
        <span className="line-clamp-1 max-w-[200px] text-xs text-muted-foreground">
          {row.remarks || "—"}
        </span>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => (
        <Button
          size="sm"
          variant="outline"
          onClick={() => setDetailsRecord(row)}
        >
          <Eye className="mr-1.5 h-3.5 w-3.5" />
          Details
        </Button>
      ),
    },
  ];

  const adminColumns: DataGridColumn<AttendanceRecord>[] = [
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
      render: (row) => (
        <span className="text-sm text-foreground">{row.departmentName ?? "Unassigned"}</span>
      ),
    },
    {
      key: "date",
      header: "Date",
      render: (row) => (
        <span className="text-sm font-medium text-foreground">
          {formatDate(row.attendanceDate)}
        </span>
      ),
    },
    {
      key: "checkIn",
      header: "Check-in",
      render: (row) => (
        <div>
          <p className="text-sm text-foreground">{formatTimeInZone(row.checkInTime, timezone)}</p>
          {row.lateMinutes > 0 ? (
            <p className="text-xs text-warning">+{row.lateMinutes}m late</p>
          ) : null}
        </div>
      ),
    },
    {
      key: "checkOut",
      header: "Check-out",
      render: (row) => (
        <span className="text-sm text-foreground">
          {formatTimeInZone(row.checkOutTime, timezone)}
        </span>
      ),
    },
    {
      key: "duration",
      header: "Duration",
      render: (row) => (
        <span className="font-medium text-foreground">
          {formatMinutesDuration(row.totalWorkingMinutes)}
        </span>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (row) => (
        <div className="flex flex-wrap items-center gap-1.5">
          <Badge variant={getAttendanceStatusVariant(row.status)}>
            {formatAttendanceStatusLabel(row.status)}
          </Badge>
          {row.manuallyCorrected ? <Badge variant="warning">Corrected</Badge> : null}
        </div>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => (
        <div className="flex items-center gap-2">
          <Button size="sm" variant="outline" onClick={() => setDetailsRecord(row)}>
            <Eye className="mr-1.5 h-3.5 w-3.5" />
            Details
          </Button>
          {canManage ? (
            <Button size="sm" variant="outline" onClick={() => setCorrectionRecord(row)}>
              <Pencil className="mr-1.5 h-3.5 w-3.5" />
              Correct
            </Button>
          ) : null}
        </div>
      ),
    },
  ];

  const reportColumns: DataGridColumn<AttendanceReportRow>[] = [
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
      key: "present",
      header: "Present",
      render: (row) => <span className="font-semibold text-success">{row.presentCount}</span>,
    },
    {
      key: "late",
      header: "Late",
      render: (row) => <span className="font-semibold text-warning">{row.lateCount}</span>,
    },
    {
      key: "halfDay",
      header: "Half day",
      render: (row) => <span>{row.halfDayCount}</span>,
    },
    {
      key: "absent",
      header: "Absent",
      render: (row) => <span className="font-semibold text-danger">{row.absentCount}</span>,
    },
    {
      key: "leave",
      header: "On leave",
      render: (row) => <span>{row.onLeaveCount}</span>,
    },
    {
      key: "worked",
      header: "Worked hours",
      render: (row) => <span>{formatMinutesDuration(row.totalWorkingMinutes)}</span>,
    },
    {
      key: "percentage",
      header: "Attendance %",
      render: (row) => (
        <Badge
          variant={
            row.attendancePercentage >= 85
              ? "success"
              : row.attendancePercentage >= 60
                ? "warning"
                : "danger"
          }
        >
          {row.attendancePercentage.toFixed(1)}%
        </Badge>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        actions={
          <div className="flex flex-wrap items-center gap-2">
            {policy ? (
              <Badge className="px-3 py-1.5 text-xs" variant="outline">
                <CalendarClock className="mr-1.5 h-3.5 w-3.5" />
                Shift {policy.workStartTime.slice(0, 5)}–{policy.workEndTime.slice(0, 5)} •{" "}
                {policy.gracePeriodMinutes}m grace • {policy.timezone}
              </Badge>
            ) : null}
            {canManage ? (
              <Button variant="outline" onClick={() => setPolicyOpen(true)}>
                <SlidersHorizontal className="mr-2 h-4 w-4" />
                Schedule policy
              </Button>
            ) : null}
          </div>
        }
        description="Track daily check-ins, inspect attendance logs, apply audited HR corrections, and analyze attendance trends."
        eyebrow="Operations"
        title="Attendance Management"
      />

      {canViewTeam ? (
        <div className="flex flex-wrap gap-2 border-b border-border pb-3">
          <Button
            variant={activeTab === "my" ? "primary" : "outline"}
            onClick={() => setActiveTab("my")}
          >
            <Clock className="mr-2 h-4 w-4" />
            My attendance
          </Button>
          <Button
            variant={activeTab === "manage" ? "primary" : "outline"}
            onClick={() => setActiveTab("manage")}
          >
            <Users className="mr-2 h-4 w-4" />
            {canManage ? "HR attendance management" : "Team attendance"}
          </Button>
          <Button
            variant={activeTab === "reports" ? "primary" : "outline"}
            onClick={() => setActiveTab("reports")}
          >
            <BarChart3 className="mr-2 h-4 w-4" />
            Summary & reports
          </Button>
        </div>
      ) : null}

      {activeTab === "my" ? (
        <div className="space-y-6">
          {/* Today's Attendance Dashboard */}
          {todayQuery.isLoading ? (
            <Card className="p-6">
              <Skeleton className="h-36 w-full" />
            </Card>
          ) : todayQuery.isError ? (
            <ErrorState
              description={extractApiError(todayQuery.error, "Unable to load today's attendance.").message}
              title="Today's attendance unavailable"
              onRetry={() => todayQuery.refetch()}
            />
          ) : today ? (
            <Card className="p-6">
              <div className="flex flex-col gap-6 lg:flex-row lg:items-center lg:justify-between">
                <div className="space-y-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                      Today ({formatDate(today.attendanceDate)} • {today.timezone})
                    </span>
                    <Badge variant={getAttendanceStatusVariant(today.displayStatus)}>
                      {formatAttendanceStatusLabel(today.displayStatus)}
                    </Badge>
                    {todayRecord && todayRecord.lateMinutes > 0 ? (
                      <Badge variant="warning">Late arrival (+{todayRecord.lateMinutes}m)</Badge>
                    ) : todayRecord?.checkInTime ? (
                      <Badge variant="success">On time</Badge>
                    ) : null}
                  </div>
                  <div className="grid grid-cols-2 gap-4 pt-2 sm:grid-cols-4">
                    <div>
                      <p className="text-xs text-muted-foreground">Check-in</p>
                      <p className="text-base font-bold text-foreground">
                        {formatTimeInZone(todayRecord?.checkInTime, timezone)}
                      </p>
                    </div>
                    <div>
                      <p className="text-xs text-muted-foreground">Check-out</p>
                      <p className="text-base font-bold text-foreground">
                        {formatTimeInZone(todayRecord?.checkOutTime, timezone)}
                      </p>
                    </div>
                    <div>
                      <p className="text-xs text-muted-foreground">Working duration</p>
                      <p className="text-base font-bold text-foreground">
                        {formatMinutesDuration(todayRecord?.totalWorkingMinutes)}
                      </p>
                    </div>
                    <div>
                      <p className="text-xs text-muted-foreground">Early departure</p>
                      <p className="text-base font-bold text-foreground">
                        {todayRecord && todayRecord.earlyDepartureMinutes > 0
                          ? `${todayRecord.earlyDepartureMinutes}m`
                          : "—"}
                      </p>
                    </div>
                  </div>
                </div>

                <div className="flex w-full flex-col gap-3 lg:max-w-sm">
                  {actionError ? (
                    <div className="rounded-lg border border-danger/30 bg-danger/10 px-3 py-2 text-xs text-danger">
                      {actionError}
                    </div>
                  ) : null}
                  <Input
                    disabled={isActionPending || (!today.canCheckIn && !today.canCheckOut)}
                    placeholder="Optional shift remarks..."
                    value={todayRemarks}
                    onChange={(event) => setTodayRemarks(event.target.value)}
                  />
                  <div className="flex gap-3">
                    <Button
                      className="flex-1"
                      disabled={!today.canCheckIn || isActionPending}
                      onClick={handleCheckIn}
                    >
                      {checkInMutation.isPending ? (
                        <Loader className="mr-2 h-4 w-4" />
                      ) : (
                        <LogIn className="mr-2 h-4 w-4" />
                      )}
                      {today.checkedIn ? "Checked in" : "Check in"}
                    </Button>
                    <Button
                      className="flex-1"
                      disabled={!today.canCheckOut || isActionPending}
                      variant="outline"
                      onClick={handleCheckOut}
                    >
                      {checkOutMutation.isPending ? (
                        <Loader className="mr-2 h-4 w-4" />
                      ) : (
                        <LogOut className="mr-2 h-4 w-4" />
                      )}
                      {today.checkedOut ? "Checked out" : "Check out"}
                    </Button>
                  </div>
                </div>
              </div>
            </Card>
          ) : null}

          {mySummaryQuery.data ? (
            <AttendanceSummaryCards compact summary={mySummaryQuery.data} />
          ) : null}

          {/* My Attendance History */}
          <Card className="p-5">
            <div className="mb-4 flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
              <div>
                <h2 className="text-lg font-bold text-foreground">My attendance history</h2>
                <p className="text-xs text-muted-foreground">
                  Filter your logs by month, date range, or attendance status.
                </p>
              </div>
              <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
                <div>
                  <label className="mb-1 block text-xs text-muted-foreground" htmlFor="my-month">
                    Month
                  </label>
                  <Input
                    id="my-month"
                    type="month"
                    value={myMonth}
                    onChange={(event) => {
                      setMyMonth(event.target.value);
                      setMyStartDate("");
                      setMyEndDate("");
                      setMyPage(0);
                    }}
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs text-muted-foreground" htmlFor="my-start">
                    From date
                  </label>
                  <Input
                    id="my-start"
                    type="date"
                    value={myStartDate}
                    onChange={(event) => {
                      setMyStartDate(event.target.value);
                      setMyMonth("");
                      setMyPage(0);
                    }}
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs text-muted-foreground" htmlFor="my-end">
                    To date
                  </label>
                  <Input
                    id="my-end"
                    type="date"
                    value={myEndDate}
                    onChange={(event) => {
                      setMyEndDate(event.target.value);
                      setMyMonth("");
                      setMyPage(0);
                    }}
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs text-muted-foreground" htmlFor="my-status">
                    Status
                  </label>
                  <select
                    id="my-status"
                    className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
                    value={myStatus}
                    onChange={(event) => {
                      setMyStatus(event.target.value as AttendanceStatus | "ALL");
                      setMyPage(0);
                    }}
                  >
                    <option value="ALL">All statuses</option>
                    {ATTENDANCE_STATUS_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>
                        {opt.label}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="flex items-end">
                  <Button
                    className="w-full"
                    variant="outline"
                    onClick={() => {
                      setMyMonth("");
                      setMyStartDate("");
                      setMyEndDate("");
                      setMyStatus("ALL");
                      setMyPage(0);
                    }}
                  >
                    Reset
                  </Button>
                </div>
              </div>
            </div>

            {myHistoryQuery.isLoading ? (
              <div className="space-y-3">
                <Skeleton className="h-10 w-full" />
                <Skeleton className="h-10 w-full" />
                <Skeleton className="h-10 w-full" />
              </div>
            ) : myHistoryQuery.isError ? (
              <ErrorState
                description={extractApiError(myHistoryQuery.error, "Unable to load attendance history.").message}
                title="Unable to load attendance history"
                onRetry={() => myHistoryQuery.refetch()}
              />
            ) : myHistoryQuery.data ? (
              <>
                <DataGrid
                  columns={myHistoryColumns}
                  emptyState={
                    <EmptyState
                      description="No attendance records found for the selected period."
                      icon={ClipboardCheck}
                      title="No attendance history"
                    />
                  }
                  getRowKey={(row) => row.id}
                  rows={myHistoryQuery.data.items}
                />
                <div className="mt-4">
                  <Pagination
                    page={myHistoryQuery.data.page + 1}
                    totalPages={Math.max(myHistoryQuery.data.totalPages, 1)}
                    onNext={() => setMyPage((p) => p + 1)}
                    onPrevious={() => setMyPage((p) => Math.max(0, p - 1))}
                  />
                </div>
              </>
            ) : null}
          </Card>
        </div>
      ) : null}

      {activeTab === "manage" && canViewTeam ? (
        <Card className="p-5">
          <div className="mb-4 grid gap-3 lg:grid-cols-6">
            <div className="lg:col-span-2">
              <SearchInput
                placeholder="Search by employee name or code..."
                value={adminSearch}
                onChange={(event) => {
                  setAdminSearch(event.target.value);
                  setAdminPage(0);
                }}
              />
            </div>
            <select
              aria-label="Filter by department"
              className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
              value={adminDepartmentId}
              onChange={(event) => {
                setAdminDepartmentId(event.target.value);
                setAdminPage(0);
              }}
            >
              <option value="ALL">All departments</option>
              {(departmentsQuery.data?.items ?? []).map((dept) => (
                <option key={dept.id} value={dept.id}>
                  {dept.departmentName}
                </option>
              ))}
            </select>
            <Input
              aria-label="Start date"
              type="date"
              value={adminStartDate}
              onChange={(event) => {
                setAdminStartDate(event.target.value);
                setAdminPage(0);
              }}
            />
            <Input
              aria-label="End date"
              type="date"
              value={adminEndDate}
              onChange={(event) => {
                setAdminEndDate(event.target.value);
                setAdminPage(0);
              }}
            />
            <div className="flex gap-2">
              <select
                aria-label="Filter by status"
                className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
                value={adminStatus}
                onChange={(event) => {
                  setAdminStatus(event.target.value as AttendanceStatus | "ALL");
                  setAdminPage(0);
                }}
              >
                <option value="ALL">All statuses</option>
                {ATTENDANCE_STATUS_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
              <Button
                variant="outline"
                onClick={() => {
                  setAdminSearch("");
                  setAdminDepartmentId("ALL");
                  setAdminStartDate("");
                  setAdminEndDate("");
                  setAdminStatus("ALL");
                  setAdminPage(0);
                }}
              >
                Reset
              </Button>
            </div>
          </div>

          {adminAttendanceQuery.isLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-10 w-full" />
            </div>
          ) : adminAttendanceQuery.isError ? (
            <ErrorState
              description={extractApiError(adminAttendanceQuery.error, "Unable to load organization attendance.").message}
              title="Unable to load organization attendance"
              onRetry={() => adminAttendanceQuery.refetch()}
            />
          ) : adminAttendanceQuery.data ? (
            <>
              <DataGrid
                columns={adminColumns}
                emptyState={
                  <EmptyState
                    description="No attendance logs match the selected filters."
                    icon={Users}
                    title="No attendance records found"
                  />
                }
                getRowKey={(row) => row.id}
                rows={adminAttendanceQuery.data.items}
              />
              <div className="mt-4">
                <Pagination
                  page={adminAttendanceQuery.data.page + 1}
                  totalPages={Math.max(adminAttendanceQuery.data.totalPages, 1)}
                  onNext={() => setAdminPage((p) => p + 1)}
                  onPrevious={() => setAdminPage((p) => Math.max(0, p - 1))}
                />
              </div>
            </>
          ) : null}
        </Card>
      ) : null}

      {activeTab === "reports" && canViewTeam ? (
        <div className="space-y-6">
          <Card className="p-5">
            <div className="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
              <div className="grid flex-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
                <SearchInput
                  placeholder="Search employee in report..."
                  value={reportSearch}
                  onChange={(event) => {
                    setReportSearch(event.target.value);
                    setReportPage(0);
                  }}
                />
                <select
                  aria-label="Filter report by department"
                  className="flex h-10 w-full rounded-lg border border-input bg-card px-3 py-2 text-sm text-foreground outline-none transition focus:ring-2 focus:ring-ring"
                  value={reportDepartmentId}
                  onChange={(event) => {
                    setReportDepartmentId(event.target.value);
                    setReportPage(0);
                  }}
                >
                  <option value="ALL">All departments</option>
                  {(departmentsQuery.data?.items ?? []).map((dept) => (
                    <option key={dept.id} value={dept.id}>
                      {dept.departmentName}
                    </option>
                  ))}
                </select>
                <Input
                  aria-label="Report start date"
                  type="date"
                  value={reportStartDate}
                  onChange={(event) => {
                    setReportStartDate(event.target.value);
                    setReportPage(0);
                  }}
                />
                <Input
                  aria-label="Report end date"
                  type="date"
                  value={reportEndDate}
                  onChange={(event) => {
                    setReportEndDate(event.target.value);
                    setReportPage(0);
                  }}
                />
              </div>
              <div className="flex flex-wrap gap-2">
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => {
                    const isoToday = today?.attendanceDate ?? new Date().toISOString().slice(0, 10);
                    setReportStartDate(isoToday);
                    setReportEndDate(isoToday);
                    setReportPage(0);
                  }}
                >
                  Daily ({today?.attendanceDate ? formatDate(today.attendanceDate) : "Today"})
                </Button>
                <Button
                  size="sm"
                  variant="outline"
                  onClick={() => {
                    setReportSearch("");
                    setReportDepartmentId("ALL");
                    setReportStartDate("");
                    setReportEndDate("");
                    setReportPage(0);
                  }}
                >
                  Monthly / Reset
                </Button>
              </div>
            </div>
          </Card>

          {reportsQuery.isLoading ? (
            <Card className="p-6">
              <Skeleton className="h-44 w-full" />
            </Card>
          ) : reportsQuery.isError ? (
            <ErrorState
              description={extractApiError(reportsQuery.error, "Unable to generate attendance report.").message}
              title="Unable to generate attendance report"
              onRetry={() => reportsQuery.refetch()}
            />
          ) : reportsQuery.data ? (
            <>
              <AttendanceSummaryCards summary={reportsQuery.data.summary} />

              <Card className="p-5">
                <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="text-lg font-bold text-foreground">
                      Employee attendance breakdown
                    </h2>
                    <p className="text-xs text-muted-foreground">
                      Period: {formatDate(reportsQuery.data.summary.startDate)} –{" "}
                      {formatDate(reportsQuery.data.summary.endDate)}. Leave counts reflect approved/recorded `ON_LEAVE` attendance entries.
                    </p>
                  </div>
                </div>
                <DataGrid
                  columns={reportColumns}
                  emptyState={
                    <EmptyState
                      description="No attendance records exist for the selected reporting range."
                      icon={BarChart3}
                      title="No report data"
                    />
                  }
                  getRowKey={(row) => row.employeeId}
                  rows={reportsQuery.data.employees.items}
                />
                <div className="mt-4">
                  <Pagination
                    page={reportsQuery.data.employees.page + 1}
                    totalPages={Math.max(reportsQuery.data.employees.totalPages, 1)}
                    onNext={() => setReportPage((p) => p + 1)}
                    onPrevious={() => setReportPage((p) => Math.max(0, p - 1))}
                  />
                </div>
              </Card>
            </>
          ) : null}
        </div>
      ) : null}

      <AttendanceDetailsDrawer
        open={Boolean(detailsRecord)}
        onOpenChange={(open) => {
          if (!open) {
            setDetailsRecord(null);
          }
        }}
        record={detailsRecord}
        timezone={timezone}
      />

      <AttendanceCorrectionDialog
        open={Boolean(correctionRecord)}
        onOpenChange={(open) => {
          if (!open) {
            setCorrectionRecord(null);
          }
        }}
        record={correctionRecord}
        timezone={timezone}
      />

      <AttendancePolicyDialog
        open={policyOpen}
        onOpenChange={setPolicyOpen}
        policy={policy}
      />
    </div>
  );
}
