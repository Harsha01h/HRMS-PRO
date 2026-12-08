import type {
  AttendanceTrends,
  DepartmentDistributionItem,
  EmployeeGrowthResponse,
  LeaveSummaryDashboard,
} from "@/types/dashboard";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";

export function AttendanceTrendChart({
  data,
}: {
  data: AttendanceTrends;
}) {
  const maxTotal = Math.max(
    1,
    ...data.points.map(
      (p) => p.presentCount + p.lateCount + p.halfDayCount + p.absentCount + p.onLeaveCount,
    ),
  );
  const hasAnyLogs =
    data.totalPresent +
      data.totalLate +
      data.totalHalfDay +
      data.totalAbsent +
      data.totalOnLeave >
    0;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3 text-xs">
        <div className="flex flex-wrap items-center gap-3">
          <span className="inline-flex items-center gap-1.5 text-muted-foreground">
            <span className="h-2.5 w-2.5 rounded-sm bg-emerald-500" />
            Present ({data.totalPresent})
          </span>
          <span className="inline-flex items-center gap-1.5 text-muted-foreground">
            <span className="h-2.5 w-2.5 rounded-sm bg-amber-500" />
            Late ({data.totalLate})
          </span>
          <span className="inline-flex items-center gap-1.5 text-muted-foreground">
            <span className="h-2.5 w-2.5 rounded-sm bg-sky-500" />
            Half day ({data.totalHalfDay})
          </span>
          <span className="inline-flex items-center gap-1.5 text-muted-foreground">
            <span className="h-2.5 w-2.5 rounded-sm bg-rose-500" />
            Absent ({data.totalAbsent})
          </span>
          <span className="inline-flex items-center gap-1.5 text-muted-foreground">
            <span className="h-2.5 w-2.5 rounded-sm bg-indigo-500" />
            On leave ({data.totalOnLeave})
          </span>
        </div>
        <div className="flex items-center gap-2">
          <Badge variant="outline">Avg {data.averageWorkingHours.toFixed(1)}h / shift</Badge>
          <Badge variant="outline">Compliance {data.attendancePercentage.toFixed(1)}%</Badge>
        </div>
      </div>

      {!hasAnyLogs ? (
        <div className="flex h-52 items-center justify-center rounded-2xl border border-dashed border-border bg-secondary/20 px-4 text-center text-sm text-muted-foreground">
          No attendance records logged in {data.startDate} – {data.endDate}.
        </div>
      ) : (
        <div
          aria-label={`Attendance trend chart from ${data.startDate} to ${data.endDate}`}
          className="overflow-x-auto pb-2"
          role="img"
        >
          <div className="flex h-52 min-w-[420px] items-end gap-2 rounded-2xl border border-border/70 bg-secondary/20 px-4 pb-3 pt-6">
            {data.points.map((point) => {
              const total =
                point.presentCount +
                point.lateCount +
                point.halfDayCount +
                point.absentCount +
                point.onLeaveCount;
              const barPct = total > 0 ? Math.max(8, Math.round((total / maxTotal) * 100)) : 0;
              const dateLabel = point.date.slice(5);

              return (
                <div
                  className="group flex h-full flex-1 flex-col items-center justify-end gap-1.5"
                  key={point.date}
                  title={`${point.date}: Present ${point.presentCount}, Late ${point.lateCount}, Half day ${point.halfDayCount}, Absent ${point.absentCount}, On leave ${point.onLeaveCount}, Avg ${point.averageWorkingHours.toFixed(1)}h`}
                >
                  <div className="flex h-full w-full max-w-[32px] flex-col justify-end">
                    {total > 0 ? (
                      <div
                        className="flex w-full flex-col overflow-hidden rounded-t-md"
                        style={{ height: `${barPct}%` }}
                      >
                        {point.onLeaveCount > 0 ? (
                          <div
                            className="bg-indigo-500"
                            style={{ flexGrow: point.onLeaveCount }}
                          />
                        ) : null}
                        {point.absentCount > 0 ? (
                          <div
                            className="bg-rose-500"
                            style={{ flexGrow: point.absentCount }}
                          />
                        ) : null}
                        {point.halfDayCount > 0 ? (
                          <div
                            className="bg-sky-500"
                            style={{ flexGrow: point.halfDayCount }}
                          />
                        ) : null}
                        {point.lateCount > 0 ? (
                          <div
                            className="bg-amber-500"
                            style={{ flexGrow: point.lateCount }}
                          />
                        ) : null}
                        {point.presentCount > 0 ? (
                          <div
                            className="bg-emerald-500"
                            style={{ flexGrow: point.presentCount }}
                          />
                        ) : null}
                      </div>
                    ) : (
                      <div className="h-1 w-full rounded bg-border/60" />
                    )}
                  </div>
                  <span className="text-[10px] font-medium text-muted-foreground">
                    {data.points.length <= 14 ||
                    point.date.endsWith("01") ||
                    point.date.endsWith("05") ||
                    point.date.endsWith("10") ||
                    point.date.endsWith("15") ||
                    point.date.endsWith("20") ||
                    point.date.endsWith("25") ||
                    point.date.endsWith("30")
                      ? dateLabel
                      : ""}
                  </span>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}

export function DepartmentDistributionChart({
  items,
}: {
  items: DepartmentDistributionItem[];
}) {
  const totalHeadcount = items.reduce((acc, item) => acc + item.totalEmployees, 0);

  return (
    <Card>
      <CardHeader>
        <CardTitle>Department distribution</CardTitle>
        <CardDescription>Headcount breakdown across organizational departments.</CardDescription>
      </CardHeader>
      <CardContent className="space-y-3">
        {items.length === 0 ? (
          <p className="rounded-xl border border-dashed border-border p-4 text-center text-sm text-muted-foreground">
            No departments or assigned employees found.
          </p>
        ) : (
          items.map((item) => {
            const pct =
              totalHeadcount > 0 ? Math.round((item.totalEmployees / totalHeadcount) * 100) : 0;
            return (
              <div className="space-y-1.5" key={item.departmentCode}>
                <div className="flex items-center justify-between text-xs">
                  <span className="font-semibold text-foreground">
                    {item.departmentName}{" "}
                    <span className="text-muted-foreground">({item.departmentCode})</span>
                  </span>
                  <span className="text-muted-foreground">
                    {item.activeEmployees} active / {item.totalEmployees} total ({pct}%)
                  </span>
                </div>
                <div className="h-2.5 w-full overflow-hidden rounded-full bg-secondary">
                  <div
                    aria-label={`${item.departmentName}: ${item.totalEmployees} employees`}
                    className="h-full rounded-full bg-primary transition-all"
                    style={{ width: `${Math.max(pct, item.totalEmployees > 0 ? 4 : 0)}%` }}
                  />
                </div>
              </div>
            );
          })
        )}
      </CardContent>
    </Card>
  );
}

export function EmployeeGrowthChart({ data }: { data: EmployeeGrowthResponse }) {
  const maxVal = Math.max(1, ...data.points.map((p) => p.cumulativeEmployees));
  const width = 440;
  const height = 160;
  const padX = 24;
  const padY = 18;
  const plotW = width - padX * 2;
  const plotH = height - padY * 2;

  const coords = data.points.map((pt, index) => {
    const x =
      data.points.length <= 1
        ? padX + plotW / 2
        : padX + (index / (data.points.length - 1)) * plotW;
    const y = padY + plotH - (pt.cumulativeEmployees / maxVal) * plotH;
    return { ...pt, x, y };
  });

  const polylinePoints = coords.map((c) => `${c.x},${c.y}`).join(" ");

  return (
    <Card>
      <CardHeader>
        <div className="flex items-center justify-between gap-2">
          <div>
            <CardTitle>Employee growth trend</CardTitle>
            <CardDescription>Cumulative headcount and monthly new joiners.</CardDescription>
          </div>
          <Badge variant="outline">{data.totalEmployees} total</Badge>
        </div>
      </CardHeader>
      <CardContent>
        {coords.length === 0 ? (
          <p className="rounded-xl border border-dashed border-border p-4 text-center text-sm text-muted-foreground">
            No employee joining dates available.
          </p>
        ) : (
          <div className="space-y-3">
            <svg
              aria-label="Employee growth line chart"
              className="w-full overflow-visible"
              role="img"
              viewBox={`0 0 ${width} ${height}`}
            >
              <line
                className="stroke-border"
                strokeDasharray="4 4"
                x1={padX}
                x2={width - padX}
                y1={height - padY}
                y2={height - padY}
              />
              {coords.length > 1 ? (
                <polyline
                  className="stroke-primary"
                  fill="none"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  strokeWidth="2.5"
                  points={polylinePoints}
                />
              ) : null}
              {coords.map((c) => (
                <g key={c.month}>
                  <circle className="fill-primary" cx={c.x} cy={c.y} r="4" />
                  <text
                    className="fill-muted-foreground text-[10px]"
                    textAnchor="middle"
                    x={c.x}
                    y={height - 2}
                  >
                    {c.month.slice(2)}
                  </text>
                  <text
                    className="fill-foreground text-[10px] font-semibold"
                    textAnchor="middle"
                    x={c.x}
                    y={Math.max(10, c.y - 8)}
                  >
                    {c.cumulativeEmployees}
                  </text>
                </g>
              ))}
            </svg>
            <div className="flex flex-wrap gap-2 text-xs text-muted-foreground">
              {coords
                .filter((c) => c.newJoiners > 0)
                .map((c) => (
                  <Badge key={c.month} variant="outline">
                    {c.month}: +{c.newJoiners} joined
                  </Badge>
                ))}
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}

export function LeaveOverviewCard({ data }: { data: LeaveSummaryDashboard }) {
  const statusPills = [
    { label: "Pending", count: data.pendingCount, variant: "warning" as const },
    { label: "Approved", count: data.approvedCount, variant: "success" as const },
    { label: "Rejected", count: data.rejectedCount, variant: "danger" as const },
    { label: "Cancelled", count: data.cancelledCount, variant: "outline" as const },
  ];

  return (
    <Card>
      <CardHeader>
        <CardTitle>Leave overview</CardTitle>
        <CardDescription>
          Requests across {data.startDate} – {data.endDate}.
        </CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
          {statusPills.map((pill) => (
            <div
              className="rounded-xl border border-border/70 bg-secondary/30 p-3 text-center"
              key={pill.label}
            >
              <p className="text-[11px] uppercase tracking-wide text-muted-foreground">
                {pill.label}
              </p>
              <p className="mt-1 text-lg font-bold text-foreground">{pill.count}</p>
            </div>
          ))}
        </div>
        {data.byType.length > 0 ? (
          <div className="space-y-2 border-t border-border pt-3">
            {data.byType.map((t) => (
              <div
                className="flex items-center justify-between text-xs"
                key={t.leaveTypeCode}
              >
                <span className="font-medium text-foreground">
                  {t.leaveTypeName} ({t.leaveTypeCode})
                </span>
                <span className="text-muted-foreground">
                  {t.requestCount} requests • {t.totalDays} days
                </span>
              </div>
            ))}
          </div>
        ) : (
          <p className="text-xs text-muted-foreground">No leave requests recorded in period.</p>
        )}
      </CardContent>
    </Card>
  );
}
