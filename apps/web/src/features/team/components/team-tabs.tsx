import { useState } from "react";
import {
  Cake,
  CalendarDays,
  CheckCircle2,
  ChevronDown,
  ChevronRight,
  Clock,
  GitFork,
  Search,
  Users,
  XCircle,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Loader } from "@/components/ui/loader";
import { extractApiError } from "@/features/departments/lib/api-error";
import {
  useApproveLeaveMutation,
  useRejectLeaveMutation,
} from "@/features/leave/hooks/use-leave";
import { formatDate } from "@/lib/utils";
import type { EmploymentStatus } from "@/types/employee";
import type { HierarchyNode, TeamMemberItem } from "@/types/team";
import {
  useTeamAttendanceQuery,
  useTeamHierarchyQuery,
  useTeamLeavesQuery,
  useTeamMembersQuery,
} from "../hooks/use-team";

export function TeamDirectoryTab() {
  const navigate = useNavigate();
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<EmploymentStatus | "">("");
  const [directOnly, setDirectOnly] = useState(false);

  const query = useTeamMembersQuery({
    search: search || undefined,
    employmentStatus: statusFilter || undefined,
    directOnly: directOnly || undefined,
  });

  const members = query.data ?? [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-2">
          <div className="relative">
            <Search className="absolute top-2.5 left-2.5 h-4 w-4 text-muted-foreground" />
            <Input
              className="h-9 w-64 pl-8 text-xs"
              placeholder="Search name, code, designation..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <select
            className="h-9 rounded-md border bg-background px-2 text-xs"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as EmploymentStatus | "")}
          >
            <option value="">All Statuses</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="ON_LEAVE">ON_LEAVE</option>
            <option value="INACTIVE">INACTIVE</option>
            <option value="TERMINATED">TERMINATED</option>
          </select>
          <label className="flex items-center gap-1.5 text-xs text-muted-foreground">
            <input
              type="checkbox"
              checked={directOnly}
              onChange={(e) => setDirectOnly(e.target.checked)}
            />
            Direct Reports Only
          </label>
        </div>
        <Badge variant="outline" className="text-xs">
          {members.length} team member(s)
        </Badge>
      </div>

      {query.isLoading ? (
        <Loader />
      ) : members.length === 0 ? (
        <EmptyState
          icon={Users}
          title="No reporting team members matched"
          description="Either you have no assigned direct reports or none match the selected filters."
        />
      ) : (
        <div className="grid gap-3 md:grid-cols-2 lg:grid-cols-3">
          {members.map((m: TeamMemberItem) => (
            <Card key={m.employeeId} className="flex flex-col justify-between">
              <CardHeader className="pb-2">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <CardTitle className="text-sm">{m.fullName}</CardTitle>
                    <CardDescription className="text-xs">
                      {m.designation} • {m.departmentName}
                    </CardDescription>
                  </div>
                  <Badge variant={m.employmentStatus === "ACTIVE" ? "success" : "warning"}>
                    {m.employmentStatus}
                  </Badge>
                </div>
              </CardHeader>
              <CardContent className="space-y-2 text-xs">
                <div className="flex justify-between text-muted-foreground">
                  <span>Code: {m.employeeCode}</span>
                  <span>{m.directReport ? "Direct Report" : "Indirect Report"}</span>
                </div>
                <div className="flex justify-between text-muted-foreground">
                  <span>Today:</span>
                  <Badge variant="outline" className="text-[10px]">
                    {m.todayAttendanceStatus}
                  </Badge>
                </div>
                <p className="truncate text-[11px] text-muted-foreground">{m.email} • {m.phoneNumber}</p>
                {m.directReportsCount > 0 && (
                  <p className="text-[11px] text-muted-foreground">Manages {m.directReportsCount} direct report(s)</p>
                )}
                <Button
                  size="sm"
                  variant="outline"
                  className="mt-1 w-full text-xs"
                  onClick={() => navigate(`/employees/${m.employeeId}`)}
                >
                  View Authorized Profile
                </Button>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}

function HierarchyTreeNode({ node }: { node: HierarchyNode }) {
  const [expanded, setExpanded] = useState(true);
  const navigate = useNavigate();
  const hasChildren = node.children.length > 0;

  return (
    <div className="space-y-1.5">
      <div className="flex items-center justify-between rounded-md border bg-card px-3 py-2 text-xs">
        <div className="flex items-center gap-2">
          {hasChildren ? (
            <button type="button" onClick={() => setExpanded((e) => !e)} className="p-0.5 hover:bg-accent">
              {expanded ? <ChevronDown className="h-3.5 w-3.5" /> : <ChevronRight className="h-3.5 w-3.5" />}
            </button>
          ) : (
            <span className="w-4" />
          )}
          <div>
            <span className="font-semibold">{node.fullName}</span>{" "}
            <span className="font-mono text-muted-foreground">({node.employeeCode})</span>
            <p className="text-[11px] text-muted-foreground">
              {node.designation} • {node.departmentName}
            </p>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <Badge variant={node.employmentStatus === "ACTIVE" ? "success" : "outline"}>
            {node.employmentStatus}
          </Badge>
          {node.depth > 0 && (
            <Button
              size="sm"
              variant="ghost"
              className="h-7 text-xs"
              onClick={() => navigate(`/employees/${node.employeeId}`)}
            >
              Profile
            </Button>
          )}
        </div>
      </div>

      {hasChildren && expanded && (
        <div className="ml-6 space-y-1.5 border-l pl-3">
          {node.children.map((child) => (
            <HierarchyTreeNode key={child.employeeId} node={child} />
          ))}
        </div>
      )}
    </div>
  );
}

export function TeamHierarchyTab() {
  const query = useTeamHierarchyQuery();
  if (query.isLoading) return <Loader />;
  const data = query.data;

  if (!data || !data.root) {
    return (
      <EmptyState
        icon={GitFork}
        title="No reporting hierarchy found"
        description="Your account does not currently head an employee hierarchy tree."
      />
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center gap-2 text-xs">
        <Badge variant="outline">Nodes in Hierarchy: {data.totalNodesInHierarchy}</Badge>
        <Badge variant="outline">Max Depth: {data.maxDepth}</Badge>
        {data.circularCycleDetected && (
          <Badge variant="danger">Circular Hierarchy Guard Triggered</Badge>
        )}
      </div>
      <HierarchyTreeNode node={data.root} />
    </div>
  );
}

export function TeamAttendanceAndLeavesTabs({ mode }: { mode: "attendance" | "leaves" }) {
  const attQuery = useTeamAttendanceQuery();
  const leaveQuery = useTeamLeavesQuery();
  const approveMut = useApproveLeaveMutation();
  const rejectMut = useRejectLeaveMutation();
  const [rejectComments, setRejectComments] = useState<Record<string, string>>({});

  if (mode === "attendance") {
    if (attQuery.isLoading) return <Loader />;
    const d = attQuery.data;
    if (!d) return null;

    return (
      <div className="space-y-6">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Card>
            <CardHeader className="pb-1">
              <CardDescription className="text-xs">Team Attendance Rate ({d.startDate} – {d.endDate})</CardDescription>
              <CardTitle className="text-2xl">{d.teamAttendanceRatePercentage}%</CardTitle>
            </CardHeader>
          </Card>
          <Card>
            <CardHeader className="pb-1">
              <CardDescription className="text-xs">Average Working Hours / Shift</CardDescription>
              <CardTitle className="text-2xl">{d.averageWorkingHoursPerShift}h</CardTitle>
            </CardHeader>
          </Card>
        </div>

        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center gap-2 text-sm">
              <Clock className="h-4 w-4 text-primary" /> Today’s Team Attendance Roster
            </CardTitle>
          </CardHeader>
          <CardContent className="overflow-x-auto text-xs">
            {d.todayRoster.length === 0 ? (
              <p className="py-6 text-center text-muted-foreground">No active reporting team members found.</p>
            ) : (
              <table className="w-full text-left">
                <thead className="border-b text-muted-foreground">
                  <tr>
                    <th className="py-2">Employee</th>
                    <th className="py-2">Department</th>
                    <th className="py-2">Status</th>
                    <th className="py-2 text-right">Working Min</th>
                    <th className="py-2 text-right">Late Min</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {d.todayRoster.map((r) => (
                    <tr key={r.employeeId}>
                      <td className="py-2 font-medium">{r.fullName} ({r.employeeCode})</td>
                      <td className="py-2">{r.departmentName}</td>
                      <td className="py-2">
                        <Badge variant="outline">{r.status ?? "NOT_CHECKED_IN"}</Badge>
                      </td>
                      <td className="py-2 text-right">{r.totalWorkingMinutes ?? "—"}</td>
                      <td className="py-2 text-right">{r.lateMinutes ?? "—"}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </CardContent>
        </Card>

        {d.dailyTrends.length > 0 && (
          <Card>
            <CardHeader className="pb-2">
              <CardTitle className="text-sm">14-Day Attendance Trend</CardTitle>
            </CardHeader>
            <CardContent className="overflow-x-auto text-xs">
              <table className="w-full text-left">
                <thead className="border-b text-muted-foreground">
                  <tr>
                    <th className="py-1.5">Date</th>
                    <th className="py-1.5 text-right">Present</th>
                    <th className="py-1.5 text-right">Late</th>
                    <th className="py-1.5 text-right">Half Day</th>
                    <th className="py-1.5 text-right">Absent</th>
                    <th className="py-1.5 text-right">Rate</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {d.dailyTrends.map((t) => (
                    <tr key={t.date}>
                      <td className="py-1.5 font-mono">{t.date}</td>
                      <td className="py-1.5 text-right">{t.presentCount}</td>
                      <td className="py-1.5 text-right">{t.lateCount}</td>
                      <td className="py-1.5 text-right">{t.halfDayCount}</td>
                      <td className="py-1.5 text-right">{t.absentCount}</td>
                      <td className="py-1.5 text-right font-semibold">{t.attendanceRatePercentage}%</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>
        )}
      </div>
    );
  }

  if (leaveQuery.isLoading) return <Loader />;
  const l = leaveQuery.data;
  if (!l) return null;

  const handleApprove = async (leaveId: string) => {
    try {
      await approveMut.mutateAsync({ id: leaveId, comments: "Approved via My Team workspace" });
      toast.success("Leave request approved");
    } catch (err) {
      toast.error(extractApiError(err, "Unable to approve leave").message);
    }
  };

  const handleReject = async (leaveId: string) => {
    const comment = rejectComments[leaveId]?.trim() || "";
    if (comment.length < 3) {
      toast.error("Please enter a short rejection reason.");
      return;
    }
    try {
      await rejectMut.mutateAsync({ id: leaveId, comments: comment });
      toast.success("Leave request rejected");
    } catch (err) {
      toast.error(extractApiError(err, "Unable to reject leave").message);
    }
  };

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="flex items-center gap-2 text-sm">
            <CalendarDays className="h-4 w-4 text-primary" /> Pending Leave Approvals ({l.pendingCount})
          </CardTitle>
        </CardHeader>
        <CardContent className="space-y-3 text-xs">
          {l.pendingApprovals.length === 0 ? (
            <p className="py-4 text-center text-muted-foreground">No pending leave requests in your team queue.</p>
          ) : (
            l.pendingApprovals.map((req) => (
              <div key={req.leaveRequestId} className="space-y-2 rounded-lg border p-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <span className="font-semibold">{req.employeeName} ({req.employeeCode})</span> •{" "}
                    <span>{req.leaveTypeName}</span>
                    <p className="text-muted-foreground">
                      {formatDate(req.startDate)} → {formatDate(req.endDate)} ({req.totalDays} day(s)) • {req.reason}
                    </p>
                  </div>
                  <div className="flex flex-wrap items-center gap-2">
                    <Input
                      className="h-8 w-44 text-xs"
                      placeholder="Rejection comment..."
                      value={rejectComments[req.leaveRequestId] ?? ""}
                      onChange={(e) =>
                        setRejectComments((prev) => ({ ...prev, [req.leaveRequestId]: e.target.value }))
                      }
                    />
                    <Button
                      size="sm"
                      onClick={() => handleApprove(req.leaveRequestId)}
                      disabled={approveMut.isPending}
                      className="gap-1"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" /> Approve
                    </Button>
                    <Button
                      size="sm"
                      variant="danger"
                      onClick={() => handleReject(req.leaveRequestId)}
                      disabled={rejectMut.isPending}
                      className="gap-1"
                    >
                      <XCircle className="h-3.5 w-3.5" /> Reject
                    </Button>
                  </div>
                </div>
              </div>
            ))
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">
            Team Leave Calendar ({l.startDate} – {l.endDate})
          </CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {l.teamCalendar.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No team leave planned in this calendar window.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Employee</th>
                  <th className="py-2">Leave Type</th>
                  <th className="py-2">Dates</th>
                  <th className="py-2 text-right">Days</th>
                  <th className="py-2">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {l.teamCalendar.map((item) => (
                  <tr key={item.leaveRequestId}>
                    <td className="py-2 font-medium">{item.employeeName}</td>
                    <td className="py-2">{item.leaveTypeName}</td>
                    <td className="py-2 font-mono">{item.startDate} → {item.endDate}</td>
                    <td className="py-2 text-right">{item.totalDays}</td>
                    <td className="py-2">
                      <Badge variant={item.status === "APPROVED" ? "success" : "warning"}>
                        {item.status}
                      </Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </CardContent>
      </Card>
    </div>
  );
}

export { Cake };
