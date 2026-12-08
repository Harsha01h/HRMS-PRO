import { useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  ArrowRight,
  BriefcaseBusiness,
  CalendarDays,
  CheckCircle2,
  ClipboardCheck,
  Clock3,
  LogIn,
  LogOut,
  RefreshCw,
  Stamp,
  UserCheck,
  Users2,
} from "lucide-react";
import { toast } from "sonner";
import { useAppSelector } from "@/app/hooks";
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
import { PageHeader } from "@/components/ui/page-header";
import { Skeleton } from "@/components/ui/skeleton";
import { roleLabels } from "@/constants/roles";
import {
  useCheckInMutation,
  useCheckOutMutation,
} from "@/features/attendance/hooks/use-attendance";
import {
  formatAttendanceStatusLabel,
  formatMinutesDuration,
  formatTimeInZone,
  getAttendanceStatusVariant,
} from "@/features/attendance/lib/attendance-format";
import { selectCurrentUser } from "@/features/auth/selectors";
import {
  AttendanceTrendChart,
  DepartmentDistributionChart,
  EmployeeGrowthChart,
  LeaveOverviewCard,
} from "@/features/dashboard/components/dashboard-charts";
import {
  useDashboardAttendanceTrendsQuery,
  useDashboardDepartmentDistributionQuery,
  useDashboardEmployeeGrowthQuery,
  useDashboardLeaveSummaryQuery,
  useDashboardRecentActivityQuery,
  useDashboardSummaryQuery,
  useDashboardUpcomingEventsQuery,
} from "@/features/dashboard/hooks/use-dashboard";
import { extractApiError } from "@/features/departments/lib/api-error";
import { formatDaysCount } from "@/features/leave/lib/leave-format";
import { formatDate } from "@/lib/utils";

export function DashboardPage() {
  const navigate = useNavigate();
  const currentUser = useAppSelector(selectCurrentUser);
  const role = currentUser?.role;
  const isAdmin = role === "SUPER_ADMIN" || role === "HR_ADMIN";
  const isManager = role === "SENIOR_MANAGER";
  const isEmployee = role === "EMPLOYEE";

  const [trendDays, setTrendDays] = useState<7 | 30>(7);
  const [trendStartDate, setTrendStartDate] = useState("");
  const [trendEndDate, setTrendEndDate] = useState("");
  const [activityPage, setActivityPage] = useState(0);

  const summaryQuery = useDashboardSummaryQuery();
  const trendsQuery = useDashboardAttendanceTrendsQuery(
    trendDays,
    trendStartDate || undefined,
    trendEndDate || undefined,
  );
  const leaveSummaryQuery = useDashboardLeaveSummaryQuery();
  const deptDistQuery = useDashboardDepartmentDistributionQuery(isAdmin);
  const growthQuery = useDashboardEmployeeGrowthQuery(6, isAdmin);
  const activityQuery = useDashboardRecentActivityQuery(activityPage, 6);
  const upcomingQuery = useDashboardUpcomingEventsQuery(30);

  const checkInMutation = useCheckInMutation();
  const checkOutMutation = useCheckOutMutation();

  const summary = summaryQuery.data;
  const timezone = summary?.timezone ?? "Asia/Kolkata";
  const admin = summary?.adminMetrics ?? null;
  const manager = summary?.managerMetrics ?? null;
  const personal = summary?.employeeMetrics ?? null;

  async function handleQuickCheckIn() {
    try {
      await checkInMutation.mutateAsync(undefined);
      toast.success("Checked in successfully from dashboard.");
    } catch (error) {
      toast.error(extractApiError(error, "Unable to check in.").message);
    }
  }

  async function handleQuickCheckOut() {
    try {
      await checkOutMutation.mutateAsync(undefined);
      toast.success("Checked out successfully from dashboard.");
    } catch (error) {
      toast.error(extractApiError(error, "Unable to check out.").message);
    }
  }

  function refreshDashboard() {
    summaryQuery.refetch();
    trendsQuery.refetch();
    leaveSummaryQuery.refetch();
    activityQuery.refetch();
    upcomingQuery.refetch();
    if (isAdmin) {
      deptDistQuery.refetch();
      growthQuery.refetch();
    }
  }

  const quickActions: Array<{ label: string; to: string }> = isAdmin
    ? [
        { label: "Manage employees", to: "/employees" },
        { label: "Manage departments", to: "/departments" },
        { label: "Review attendance & corrections", to: "/attendance" },
        { label: "Review leave approvals", to: "/leave" },
      ]
    : isManager
      ? [
          { label: "View team attendance", to: "/attendance" },
          { label: "Review pending leave requests", to: "/leave-approval" },
          { label: "Browse team directory", to: "/employees" },
          { label: "View my profile", to: "/my-profile" },
        ]
      : [
          { label: "Open full attendance log", to: "/attendance" },
          { label: "Apply for leave & view balances", to: "/leave" },
          { label: "Update my profile", to: "/my-profile" },
          { label: "View departments directory", to: "/departments" },
        ];

  return (
    <div className="space-y-6">
      <PageHeader
        actions={
          <div className="flex flex-wrap items-center gap-2">
            {summary ? (
              <Badge variant="outline">
                {formatDate(summary.today)} • {timezone}
              </Badge>
            ) : null}
            <Button
              disabled={summaryQuery.isFetching}
              type="button"
              variant="outline"
              onClick={refreshDashboard}
            >
              <RefreshCw
                className={`mr-2 h-4 w-4 ${summaryQuery.isFetching ? "animate-spin" : ""}`}
              />
              Refresh
            </Button>
          </div>
        }
        description={
          isAdmin
            ? "Live organization overview across workforce headcount, attendance compliance, leaves, and activity."
            : isManager
              ? "Live metrics and approvals scoped strictly to your direct reports and headed departments."
              : `Signed in as ${currentUser ? roleLabels[currentUser.role] : "Employee"}. Track today's attendance, leave balances, and personal activity.`
        }
        eyebrow="Command Center"
        title={
          isAdmin
            ? "Workforce command center"
            : isManager
              ? "Team operations dashboard"
              : "My HR workspace"
        }
      />

      {/* Primary KPI Section */}
      {summaryQuery.isLoading ? (
        <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
          {Array.from({ length: 4 }).map((_, i) => (
            <Skeleton className="h-32 w-full" key={i} />
          ))}
        </div>
      ) : summaryQuery.isError ? (
        <ErrorState
          description={
            extractApiError(summaryQuery.error, "Unable to load dashboard metrics.").message
          }
          title="Dashboard metrics unavailable"
          onRetry={() => summaryQuery.refetch()}
        />
      ) : (
        <>
          {isAdmin && admin ? (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Total workforce</CardDescription>
                    <CardTitle className="mt-1 text-3xl">{admin.totalEmployees}</CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <Users2 className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent className="flex flex-wrap gap-1.5">
                  <Badge variant="success">{admin.activeEmployees} active</Badge>
                  <Badge variant="outline">{admin.inactiveEmployees} inactive</Badge>
                  <Badge variant="outline">+{admin.recentEmployeeAdditions} in 30d</Badge>
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Departments</CardDescription>
                    <CardTitle className="mt-1 text-3xl">{admin.totalDepartments}</CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <BriefcaseBusiness className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent>
                  <Badge variant="success">{admin.activeDepartments} active departments</Badge>
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Attendance compliance (MTD)</CardDescription>
                    <CardTitle className="mt-1 text-3xl">
                      {admin.attendanceRateAvailable
                        ? `${admin.attendancePercentage.toFixed(1)}%`
                        : "Unavailable"}
                    </CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <Clock3 className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent className="flex flex-wrap gap-1.5">
                  <Badge variant="success">{admin.presentToday} checked in today</Badge>
                  {admin.lateToday > 0 ? (
                    <Badge variant="warning">{admin.lateToday} late</Badge>
                  ) : null}
                  {admin.onLeaveToday > 0 ? (
                    <Badge variant="outline">{admin.onLeaveToday} on leave</Badge>
                  ) : null}
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Pending leave approvals</CardDescription>
                    <CardTitle className="mt-1 text-3xl">{admin.pendingLeaveRequests}</CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <Stamp className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent className="flex flex-wrap gap-1.5">
                  <Badge variant="success">{admin.approvedLeaveRequests} approved</Badge>
                  <Badge variant="danger">{admin.rejectedLeaveRequests} rejected</Badge>
                  {admin.latestPayrollPeriod ? (
                    <button
                      type="button"
                      onClick={() => navigate("/payroll")}
                      className="inline-flex items-center gap-1 rounded-full border border-border px-2.5 py-0.5 text-xs font-semibold text-foreground hover:bg-accent"
                    >
                      Payroll {admin.latestPayrollPeriod}: {admin.latestPayrollStatus}
                    </button>
                  ) : null}
                  {admin.openJobsCount > 0 || admin.pendingOffersCount > 0 ? (
                    <button
                      type="button"
                      onClick={() => navigate("/recruitment")}
                      className="inline-flex items-center gap-1 rounded-full border border-border px-2.5 py-0.5 text-xs font-semibold text-foreground hover:bg-accent"
                    >
                      Hiring: {admin.openJobsCount} open • {admin.pendingOffersCount} offers • {admin.monthlyHiresCount} hired
                    </button>
                  ) : null}
                  {admin.pendingDocumentVerificationsCount > 0 ||
                  admin.expiringDocumentsCount > 0 ||
                  admin.expiredDocumentsCount > 0 ||
                  admin.overdueDocumentRequestsCount > 0 ? (
                    <button
                      type="button"
                      onClick={() => navigate("/documents")}
                      className="inline-flex items-center gap-1 rounded-full border border-border px-2.5 py-0.5 text-xs font-semibold text-foreground hover:bg-accent"
                    >
                      Docs: {admin.pendingDocumentVerificationsCount} verify •{" "}
                      {admin.expiringDocumentsCount} expiring •{" "}
                      {admin.overdueDocumentRequestsCount} overdue
                    </button>
                  ) : null}
                  {admin.openSupportTicketsCount > 0 ||
                  admin.overdueSupportTicketsCount > 0 ||
                  admin.urgentSupportTicketsCount > 0 ? (
                    <button
                      type="button"
                      onClick={() => navigate("/helpdesk")}
                      className="inline-flex items-center gap-1 rounded-full border border-border px-2.5 py-0.5 text-xs font-semibold text-foreground hover:bg-accent"
                    >
                      Helpdesk: {admin.openSupportTicketsCount} open •{" "}
                      {admin.urgentSupportTicketsCount} urgent •{" "}
                      {admin.overdueSupportTicketsCount} overdue
                    </button>
                  ) : null}
                </CardContent>
              </Card>
            </div>
          ) : null}

          {isManager && manager ? (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Assigned team size</CardDescription>
                    <CardTitle className="mt-1 text-3xl">{manager.teamSize}</CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <Users2 className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent>
                  <Badge variant="success">{manager.activeTeamMembers} active members</Badge>
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Team present today</CardDescription>
                    <CardTitle className="mt-1 text-3xl">{manager.presentToday}</CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <UserCheck className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent className="flex flex-wrap gap-1.5">
                  <Badge variant="warning">{manager.lateToday} late</Badge>
                  <Badge variant="outline">{manager.onLeaveToday} on leave</Badge>
                  <Badge variant="danger">{manager.absentToday} absent</Badge>
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Team compliance (MTD)</CardDescription>
                    <CardTitle className="mt-1 text-3xl">
                      {manager.attendanceRateAvailable
                        ? `${manager.attendancePercentage.toFixed(1)}%`
                        : "Unavailable"}
                    </CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <Clock3 className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent>
                  <Badge variant="outline">Excludes sanctioned leave/holidays</Badge>
                </CardContent>
              </Card>

              <Card>
                <CardHeader className="flex flex-row items-start justify-between space-y-0 pb-2">
                  <div>
                    <CardDescription>Pending team approvals</CardDescription>
                    <CardTitle className="mt-1 text-3xl">
                      {manager.pendingTeamLeaveApprovals}
                    </CardTitle>
                  </div>
                  <div className="rounded-2xl bg-primary/10 p-3">
                    <Stamp className="h-5 w-5 text-primary" />
                  </div>
                </CardHeader>
                <CardContent className="flex flex-wrap gap-1.5">
                  <Badge variant="success">{manager.approvedTeamLeaves} approved</Badge>
                  <Badge variant="danger">{manager.rejectedTeamLeaves} rejected</Badge>
                </CardContent>
              </Card>
            </div>
          ) : null}

          {personal ? (
            <Card>
              <CardHeader className="pb-3">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <CardTitle>
                      {isEmployee ? "My attendance & leave status" : "My personal attendance"}
                    </CardTitle>
                    <CardDescription>
                      {personal.fullName} ({personal.employeeCode}) • {personal.departmentName} •{" "}
                      {personal.designation}
                    </CardDescription>
                  </div>
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge
                      variant={getAttendanceStatusVariant(
                        personal.todayAttendanceStatus ?? "NOT_CHECKED_IN",
                      )}
                    >
                      {formatAttendanceStatusLabel(
                        personal.todayAttendanceStatus ?? "NOT_CHECKED_IN",
                      )}
                    </Badge>
                    {personal.canCheckIn ? (
                      <Button
                        disabled={checkInMutation.isPending}
                        size="sm"
                        type="button"
                        onClick={handleQuickCheckIn}
                      >
                        <LogIn className="mr-1.5 h-3.5 w-3.5" />
                        Check in
                      </Button>
                    ) : null}
                    {personal.canCheckOut ? (
                      <Button
                        disabled={checkOutMutation.isPending}
                        size="sm"
                        type="button"
                        variant="outline"
                        onClick={handleQuickCheckOut}
                      >
                        <LogOut className="mr-1.5 h-3.5 w-3.5" />
                        Check out
                      </Button>
                    ) : null}
                  </div>
                </div>
              </CardHeader>
              <CardContent className="grid gap-4 md:grid-cols-4">
                <div className="rounded-xl border border-border/70 bg-secondary/30 p-3">
                  <p className="text-xs text-muted-foreground">Today check-in / out</p>
                  <p className="mt-1 font-semibold text-foreground">
                    {formatTimeInZone(personal.checkInTime, timezone)} /{" "}
                    {formatTimeInZone(personal.checkOutTime, timezone)}
                  </p>
                </div>
                <div className="rounded-xl border border-border/70 bg-secondary/30 p-3">
                  <p className="text-xs text-muted-foreground">Today duration</p>
                  <p className="mt-1 font-semibold text-foreground">
                    {formatMinutesDuration(personal.totalWorkingMinutes)}
                  </p>
                </div>
                <div className="rounded-xl border border-border/70 bg-secondary/30 p-3">
                  <p className="text-xs text-muted-foreground">Monthly attendance</p>
                  <p className="mt-1 font-semibold text-foreground">
                    {personal.monthlyRateAvailable
                      ? `${personal.monthlyAttendancePercentage.toFixed(1)}%`
                      : "Unavailable"}{" "}
                    <span className="text-xs font-normal text-muted-foreground">
                      ({personal.monthlyPresentDays}P / {personal.monthlyLateDays}L /{" "}
                      {personal.monthlyHalfDays}H)
                    </span>
                  </p>
                </div>
                <div className="rounded-xl border border-border/70 bg-secondary/30 p-3">
                  <p className="text-xs text-muted-foreground">My leave requests</p>
                  <p className="mt-1 font-semibold text-foreground">
                    {personal.pendingLeaveRequests} pending • {personal.approvedLeaveRequests}{" "}
                    approved
                  </p>
                  {personal.latestPublishedPayslipId ? (
                    <button
                      type="button"
                      onClick={() => navigate("/payroll")}
                      className="mt-2 inline-flex items-center gap-1 text-xs font-semibold text-primary hover:underline"
                    >
                      Payslip ready ({personal.latestPublishedPayslipPeriod})
                      <ArrowRight className="h-3 w-3" />
                    </button>
                  ) : null}
                  {personal.upcomingAssignedInterviewsCount > 0 ? (
                    <button
                      type="button"
                      onClick={() => navigate("/recruitment")}
                      className="mt-2 ml-3 inline-flex items-center gap-1 text-xs font-semibold text-primary hover:underline"
                    >
                      {personal.upcomingAssignedInterviewsCount} assigned interview(s)
                      <ArrowRight className="h-3 w-3" />
                    </button>
                  ) : null}
                  {personal.pendingDocumentRequestsCount > 0 ||
                  personal.rejectedDocumentsCount > 0 ||
                  personal.expiringDocumentsCount > 0 ||
                  personal.pendingPolicyAcknowledgmentsCount > 0 ? (
                    <button
                      type="button"
                      onClick={() => navigate("/documents")}
                      className="mt-2 ml-3 inline-flex items-center gap-1 text-xs font-semibold text-primary hover:underline"
                    >
                      Docs: {personal.pendingDocumentRequestsCount} req •{" "}
                      {personal.pendingPolicyAcknowledgmentsCount} ack
                      {personal.rejectedDocumentsCount > 0 ? ` • ${personal.rejectedDocumentsCount} rejected` : ""}
                      <ArrowRight className="h-3 w-3" />
                    </button>
                  ) : null}
                  {personal.myOpenTicketsCount > 0 ||
                  personal.myWaitingReplyTicketsCount > 0 ||
                  personal.myRecentlyResolvedTicketsCount > 0 ? (
                    <button
                      type="button"
                      onClick={() => navigate("/helpdesk")}
                      className="mt-2 ml-3 inline-flex items-center gap-1 text-xs font-semibold text-primary hover:underline"
                    >
                      Tickets: {personal.myOpenTicketsCount} open •{" "}
                      {personal.myWaitingReplyTicketsCount} waiting •{" "}
                      {personal.myRecentlyResolvedTicketsCount} resolved
                      <ArrowRight className="h-3 w-3" />
                    </button>
                  ) : null}
                </div>
              </CardContent>
              {isEmployee && personal.leaveBalances.length > 0 ? (
                <CardContent className="border-t border-border pt-4">
                  <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
                    Available leave balances
                  </p>
                  <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
                    {personal.leaveBalances.map((bal) => (
                      <div
                        className="flex items-center justify-between rounded-xl border border-border px-3 py-2 text-sm"
                        key={bal.id}
                      >
                        <span className="font-medium text-foreground">{bal.leaveTypeName}</span>
                        <Badge variant="outline">{formatDaysCount(bal.availableDays)}</Badge>
                      </div>
                    ))}
                  </div>
                </CardContent>
              ) : null}
            </Card>
          ) : null}
        </>
      )}

      {/* Attendance Trends & Quick Actions */}
      <div className="grid gap-4 xl:grid-cols-[1.8fr_1fr]">
        <Card>
          <CardHeader>
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div>
                <CardTitle>Attendance trends</CardTitle>
                <CardDescription>
                  Disjoint daily attendance distribution and working hours ({timezone}).
                </CardDescription>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <Button
                  size="sm"
                  type="button"
                  variant={trendDays === 7 && !trendStartDate ? "primary" : "outline"}
                  onClick={() => {
                    setTrendDays(7);
                    setTrendStartDate("");
                    setTrendEndDate("");
                  }}
                >
                  7D
                </Button>
                <Button
                  size="sm"
                  type="button"
                  variant={trendDays === 30 && !trendStartDate ? "primary" : "outline"}
                  onClick={() => {
                    setTrendDays(30);
                    setTrendStartDate("");
                    setTrendEndDate("");
                  }}
                >
                  30D
                </Button>
                <Input
                  aria-label="Trend start date"
                  className="h-8 w-36 text-xs"
                  type="date"
                  value={trendStartDate}
                  onChange={(e) => setTrendStartDate(e.target.value)}
                />
                <Input
                  aria-label="Trend end date"
                  className="h-8 w-36 text-xs"
                  type="date"
                  value={trendEndDate}
                  onChange={(e) => setTrendEndDate(e.target.value)}
                />
              </div>
            </div>
          </CardHeader>
          <CardContent>
            {trendsQuery.isLoading ? (
              <Skeleton className="h-56 w-full" />
            ) : trendsQuery.isError ? (
              <ErrorState
                description={
                  extractApiError(trendsQuery.error, "Unable to load attendance trends.").message
                }
                title="Attendance trends unavailable"
                onRetry={() => trendsQuery.refetch()}
              />
            ) : trendsQuery.data ? (
              <AttendanceTrendChart data={trendsQuery.data} />
            ) : null}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <CardTitle>Quick actions</CardTitle>
            <CardDescription>Role-authorized workspace shortcuts.</CardDescription>
          </CardHeader>
          <CardContent className="grid gap-3">
            {quickActions.map((action) => (
              <Button
                className="justify-between"
                key={action.label}
                type="button"
                variant="outline"
                onClick={() => navigate(action.to)}
              >
                <span>{action.label}</span>
                <ArrowRight className="h-4 w-4" />
              </Button>
            ))}
          </CardContent>
        </Card>
      </div>

      {/* Charts & Leave Overview */}
      {isAdmin ? (
        <div className="grid gap-4 lg:grid-cols-3">
          {deptDistQuery.isLoading ? (
            <Skeleton className="h-64 w-full" />
          ) : deptDistQuery.data ? (
            <DepartmentDistributionChart items={deptDistQuery.data} />
          ) : null}

          {growthQuery.isLoading ? (
            <Skeleton className="h-64 w-full" />
          ) : growthQuery.data ? (
            <EmployeeGrowthChart data={growthQuery.data} />
          ) : null}

          {leaveSummaryQuery.isLoading ? (
            <Skeleton className="h-64 w-full" />
          ) : leaveSummaryQuery.data ? (
            <LeaveOverviewCard data={leaveSummaryQuery.data} />
          ) : null}
        </div>
      ) : leaveSummaryQuery.data ? (
        <LeaveOverviewCard data={leaveSummaryQuery.data} />
      ) : null}

      {/* Recent Activity & Upcoming Approved Leave */}
      <div className="grid gap-4 xl:grid-cols-3">
        <Card className="xl:col-span-2">
          <CardHeader>
            <div className="flex items-center justify-between gap-2">
              <div>
                <CardTitle>Recent authorized activity</CardTitle>
                <CardDescription>
                  Audited lifecycle updates scoped to your role and reporting boundaries.
                </CardDescription>
              </div>
              {activityQuery.data && activityQuery.data.totalPages > 1 ? (
                <div className="flex gap-2">
                  <Button
                    disabled={activityQuery.data.first}
                    size="sm"
                    type="button"
                    variant="outline"
                    onClick={() => setActivityPage((p) => Math.max(0, p - 1))}
                  >
                    Prev
                  </Button>
                  <Button
                    disabled={activityQuery.data.last}
                    size="sm"
                    type="button"
                    variant="outline"
                    onClick={() => setActivityPage((p) => p + 1)}
                  >
                    Next
                  </Button>
                </div>
              ) : null}
            </div>
          </CardHeader>
          <CardContent className="space-y-3">
            {activityQuery.isLoading ? (
              Array.from({ length: 4 }).map((_, index) => (
                <Skeleton className="h-16 w-full" key={index} />
              ))
            ) : activityQuery.isError ? (
              <ErrorState
                description={
                  extractApiError(activityQuery.error, "Unable to load recent activity.").message
                }
                title="Activity unavailable"
                onRetry={() => activityQuery.refetch()}
              />
            ) : !activityQuery.data || activityQuery.data.items.length === 0 ? (
              <div className="rounded-2xl border border-dashed border-border/70 bg-background/40 p-6 text-center text-sm text-muted-foreground">
                No authorized activity events recorded yet.
              </div>
            ) : (
              activityQuery.data.items.map((item) => (
                <div
                  className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-border/70 bg-background/60 p-4"
                  key={item.id}
                >
                  <div className="space-y-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <Badge variant="outline">{item.eventType.replace(/_/g, " ")}</Badge>
                      <span className="font-semibold text-foreground">{item.title}</span>
                    </div>
                    <p className="text-sm text-muted-foreground">{item.description}</p>
                    <p className="text-xs text-muted-foreground">
                      Actor: {item.actorName ?? "System"} •{" "}
                      {new Date(item.occurredAt).toLocaleString("en-IN", {
                        day: "2-digit",
                        month: "short",
                        hour: "2-digit",
                        minute: "2-digit",
                      })}
                    </p>
                  </div>
                  {item.actionUrl ? (
                    <Button
                      size="sm"
                      type="button"
                      variant="outline"
                      onClick={() => navigate(item.actionUrl!)}
                    >
                      Open
                    </Button>
                  ) : null}
                </div>
              ))
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader>
            <div className="flex items-center justify-between gap-2">
              <div>
                <CardTitle>Upcoming approved leave</CardTitle>
                <CardDescription>Next 30 days within your access scope.</CardDescription>
              </div>
              <CalendarDays className="h-5 w-5 text-primary" />
            </div>
          </CardHeader>
          <CardContent className="space-y-3">
            {upcomingQuery.isLoading ? (
              Array.from({ length: 3 }).map((_, idx) => <Skeleton className="h-16 w-full" key={idx} />)
            ) : upcomingQuery.isError ? (
              <ErrorState
                description={
                  extractApiError(upcomingQuery.error, "Unable to load upcoming events.").message
                }
                title="Upcoming schedule unavailable"
                onRetry={() => upcomingQuery.refetch()}
              />
            ) : !upcomingQuery.data || upcomingQuery.data.length === 0 ? (
              <div className="flex flex-col items-center justify-center rounded-2xl border border-dashed border-border p-6 text-center text-sm text-muted-foreground">
                <CheckCircle2 className="mb-2 h-6 w-6 text-success" />
                No approved leaves scheduled in the next 30 days.
              </div>
            ) : (
              upcomingQuery.data.map((ev) => (
                <button
                  className="w-full rounded-2xl border border-border/70 p-3 text-left transition hover:bg-secondary/40"
                  key={ev.id}
                  type="button"
                  onClick={() => navigate(ev.actionUrl)}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-sm font-semibold text-foreground">{ev.title}</span>
                    <Badge variant="outline">{formatDaysCount(ev.totalDays)}</Badge>
                  </div>
                  <p className="mt-1 text-xs text-muted-foreground">
                    {ev.subtitle} • {ev.departmentName}
                  </p>
                  <p className="mt-1 text-xs font-medium text-primary">
                    {formatDate(ev.startDate)}
                    {ev.endDate !== ev.startDate ? ` – ${formatDate(ev.endDate)}` : ""}
                  </p>
                </button>
              ))
            )}
            <div className="border-t border-border pt-2">
              <Button
                className="w-full"
                size="sm"
                type="button"
                variant="outline"
                onClick={() =>
                  navigate(isManager ? "/leave-approval" : "/leave")
                }
              >
                <ClipboardCheck className="mr-1.5 h-3.5 w-3.5" />
                Open leave schedule
              </Button>
            </div>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
