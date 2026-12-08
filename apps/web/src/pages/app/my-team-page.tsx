import { useState } from "react";
import { Cake } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { ErrorState } from "@/components/ui/error-state";
import { Loader } from "@/components/ui/loader";
import { PageHeader } from "@/components/ui/page-header";
import { extractApiError } from "@/features/departments/lib/api-error";
import {
  TeamAttendanceAndLeavesTabs,
  TeamDirectoryTab,
  TeamHierarchyTab,
} from "@/features/team/components/team-tabs";
import { useTeamSummaryQuery } from "@/features/team/hooks/use-team";

type TeamTab = "directory" | "hierarchy" | "attendance" | "leaves";

export function MyTeamPage() {
  const [tab, setTab] = useState<TeamTab>("directory");
  const summaryQuery = useTeamSummaryQuery();

  if (summaryQuery.isLoading) return <Loader />;
  if (summaryQuery.isError || !summaryQuery.data) {
    return (
      <ErrorState
        title="Unable to load My Team workspace"
        description={extractApiError(summaryQuery.error, "Failed to verify reporting hierarchy.").message}
      />
    );
  }

  const s = summaryQuery.data;

  const tabs: Array<{ key: TeamTab; label: string }> = [
    { key: "directory", label: "Team Directory" },
    { key: "hierarchy", label: "Organization Chart" },
    { key: "attendance", label: "Attendance & Trends" },
    { key: "leaves", label: `Leave Calendar & Approvals (${s.pendingLeaveApprovalsCount})` },
  ];

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Manager Workspace"
        title="My Team"
        description="Track reporting hierarchy, live availability, attendance trends, team leave planning, and pending approvals."
      />

      {/* Team KPI Strip */}
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
        <Card>
          <CardContent className="pt-4">
            <p className="text-[11px] font-medium text-muted-foreground">Team Size</p>
            <p className="text-xl font-bold">{s.totalTeamMembers}</p>
            <p className="text-[11px] text-muted-foreground">{s.directReportsCount} direct</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-4">
            <p className="text-[11px] font-medium text-muted-foreground">Active Members</p>
            <p className="text-xl font-bold">{s.activeTeamMembers}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-4">
            <p className="text-[11px] font-medium text-muted-foreground">Present / Late Today</p>
            <p className="text-xl font-bold text-emerald-600">
              {s.presentTodayCount} / <span className="text-amber-600">{s.lateTodayCount}</span>
            </p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-4">
            <p className="text-[11px] font-medium text-muted-foreground">On Leave Today</p>
            <p className="text-xl font-bold">{s.onLeaveTodayCount}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-4">
            <p className="text-[11px] font-medium text-muted-foreground">Pending Approvals</p>
            <p className="text-xl font-bold text-amber-600">{s.pendingLeaveApprovalsCount}</p>
          </CardContent>
        </Card>
        <Card>
          <CardContent className="pt-4">
            <p className="text-[11px] font-medium text-muted-foreground">Upcoming Events</p>
            <p className="text-xl font-bold">{s.upcomingCelebrations.length}</p>
          </CardContent>
        </Card>
      </div>

      {/* Upcoming Birthdays & Work Anniversaries (No birth-year PII exposed) */}
      {s.upcomingCelebrations.length > 0 && (
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="flex items-center gap-2 text-sm">
              <Cake className="h-4 w-4 text-primary" /> Upcoming Team Milestones (Next 30 Days)
            </CardTitle>
            <CardDescription className="text-xs">
              Team birthdays (day/month only) and work anniversaries.
            </CardDescription>
          </CardHeader>
          <CardContent className="flex flex-wrap gap-2 text-xs">
            {s.upcomingCelebrations.map((c) => (
              <div
                key={`${c.employeeId}-${c.celebrationType}`}
                className="flex items-center gap-2 rounded-md border bg-muted/20 px-3 py-1.5"
              >
                <span className="font-medium">{c.fullName}</span>
                <Badge variant="outline" className="text-[10px]">
                  {c.celebrationType === "BIRTHDAY"
                    ? `Birthday • ${c.monthDayLabel}`
                    : `${c.yearsCompleted} Yr Work Anniversary • ${c.monthDayLabel}`}
                </Badge>
              </div>
            ))}
          </CardContent>
        </Card>
      )}

      <div className="flex flex-wrap gap-1.5 border-b pb-3">
        {tabs.map((item) => (
          <button
            key={item.key}
            type="button"
            onClick={() => setTab(item.key)}
            className={`rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
              tab === item.key
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-accent hover:text-foreground"
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === "directory" && <TeamDirectoryTab />}
      {tab === "hierarchy" && <TeamHierarchyTab />}
      {tab === "attendance" && <TeamAttendanceAndLeavesTabs mode="attendance" />}
      {tab === "leaves" && <TeamAttendanceAndLeavesTabs mode="leaves" />}
    </div>
  );
}
