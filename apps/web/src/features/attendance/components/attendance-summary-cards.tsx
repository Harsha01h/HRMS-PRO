import { Card } from "@/components/ui/card";
import type { AttendanceSummary } from "@/types/attendance";
import { formatMinutesDuration } from "../lib/attendance-format";

interface AttendanceSummaryCardsProps {
  summary: AttendanceSummary;
  compact?: boolean;
}

export function AttendanceSummaryCards({
  summary,
  compact = false,
}: AttendanceSummaryCardsProps) {
  const items = [
    {
      label: "Present",
      value: summary.presentCount,
      tone: "text-success",
    },
    {
      label: "Late",
      value: summary.lateCount,
      tone: "text-warning",
    },
    {
      label: "Half day",
      value: summary.halfDayCount,
      tone: "text-warning",
    },
    {
      label: "Absent",
      value: summary.absentCount,
      tone: "text-danger",
    },
    {
      label: "On leave",
      value: summary.onLeaveCount,
      tone: "text-foreground",
    },
    {
      label: "Attendance %",
      value: `${summary.attendancePercentage.toFixed(1)}%`,
      tone: "text-primary",
    },
    ...(!compact
      ? [
          {
            label: "Avg work shift",
            value: formatMinutesDuration(Math.round(summary.averageWorkingMinutes)),
            tone: "text-foreground",
          },
          {
            label: "Total logs",
            value: summary.totalRecords,
            tone: "text-foreground",
          },
        ]
      : []),
  ];

  return (
    <div
      className={`grid gap-4 ${
        compact
          ? "sm:grid-cols-3 lg:grid-cols-6"
          : "sm:grid-cols-2 lg:grid-cols-4"
      }`}
    >
      {items.map((item) => (
        <Card className="p-4" key={item.label}>
          <p className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
            {item.label}
          </p>
          <p className={`mt-2 text-2xl font-bold ${item.tone}`}>{item.value}</p>
        </Card>
      ))}
    </div>
  );
}
