import { BarChart3, Download } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import { EmptyState } from "@/components/ui/empty-state";
import { triggerBlobDownload } from "@/features/payroll/lib/payroll-format";
import { recruitmentApi } from "@/features/recruitment/api/recruitment-api";
import {
  useHiringReportQuery,
  usePipelineReportQuery,
  useRecruitmentSummaryQuery,
  useSourcePerformanceQuery,
} from "@/features/recruitment/hooks/use-recruitment";
import type { SourcePerformance } from "@/types/recruitment";

export function RecruitmentAnalyticsTab() {
  const summaryQuery = useRecruitmentSummaryQuery(true);
  const pipelineQuery = usePipelineReportQuery(true);
  const hiringQuery = useHiringReportQuery(true);
  const sourceQuery = useSourcePerformanceQuery(true);

  const sourceColumns: DataGridColumn<SourcePerformance>[] = [
    { key: "src", header: "Source", render: (r) => <span className="font-semibold">{r.source}</span> },
    { key: "cands", header: "Candidates", render: (r) => <span>{r.candidateCount}</span> },
    { key: "apps", header: "Applications", render: (r) => <span>{r.applicationCount}</span> },
    { key: "short", header: "Shortlisted+", render: (r) => <span>{r.shortlistedOrBeyondCount}</span> },
    { key: "hired", header: "Hired", render: (r) => <span className="font-bold">{r.hiredCount}</span> },
  ];

  const sum = summaryQuery.data;
  const hiring = hiringQuery.data;
  const pipeline = pipelineQuery.data;

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Recruitment Metrics & Hiring Analytics</CardTitle>
              <CardDescription>
                Real-time PostgreSQL funnel conversion, interview completion, offer acceptance, and vacancy fulfillment metrics.
              </CardDescription>
            </div>
            <Button
              size="sm"
              variant="outline"
              onClick={async () => {
                const blob = await recruitmentApi.exportCsv();
                triggerBlobDownload(blob, "recruitment-pipeline-report.csv");
              }}
            >
              <Download className="mr-1.5 h-3.5 w-3.5" />
              Export CSV
            </Button>
          </div>
        </CardHeader>
        <CardContent>
          {sum && hiring ? (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Interview Completion Rate</div>
                <div className="mt-1 text-2xl font-bold text-foreground">
                  {hiring.interviewCompletionRatePercent}%
                </div>
                <div className="text-xs text-muted-foreground">
                  {hiring.completedInterviews} / {hiring.totalInterviews} interviews
                </div>
              </div>
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Offer Acceptance Rate</div>
                <div className="mt-1 text-2xl font-bold text-foreground">
                  {hiring.offerAcceptanceRatePercent}%
                </div>
                <div className="text-xs text-muted-foreground">
                  {hiring.acceptedOffers} / {hiring.releasedOrDecidedOffers} decided
                </div>
              </div>
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Vacancy Fulfillment Rate</div>
                <div className="mt-1 text-2xl font-bold text-primary">
                  {hiring.vacancyFulfillmentRatePercent}%
                </div>
                <div className="text-xs text-muted-foreground">
                  {hiring.filledVacancies} / {hiring.totalVacancies} total vacancies
                </div>
              </div>
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Avg Time to Hire / Fill</div>
                <div className="mt-1 text-xl font-bold text-foreground">
                  {hiring.averageTimeToHireDays != null ? `${hiring.averageTimeToHireDays}d` : "—"} /{" "}
                  {hiring.averageTimeToFillDays != null ? `${hiring.averageTimeToFillDays}d` : "—"}
                </div>
                <div className="text-[11px] text-muted-foreground">
                  {hiring.timeToHireDefinition}
                </div>
              </div>
            </div>
          ) : null}
        </CardContent>
      </Card>

      {pipeline ? (
        <Card>
          <CardHeader>
            <CardTitle>Department Hiring Activity</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="grid gap-3 md:grid-cols-2 lg:grid-cols-4">
              {pipeline.departmentApplications.map((d) => (
                <div key={d.departmentName} className="rounded-xl border border-border p-3 text-sm">
                  <div className="font-semibold text-foreground">{d.departmentName}</div>
                  <div className="mt-1 text-xs text-muted-foreground">
                    Applications: {d.applicationCount} • Open Vacancies: {d.openVacancies} • Hired:{" "}
                    {d.hiredCount}
                  </div>
                </div>
              ))}
            </div>
          </CardContent>
        </Card>
      ) : null}

      <Card>
        <CardHeader>
          <CardTitle>Source Performance Breakdown</CardTitle>
        </CardHeader>
        <CardContent>
          <DataGrid
            columns={sourceColumns}
            emptyState={
              <EmptyState
                description="Candidate sourcing distribution appears once applications are created."
                icon={BarChart3}
                title="No source data yet"
              />
            }
            getRowKey={(r) => r.source}
            rows={sourceQuery.data ?? []}
          />
        </CardContent>
      </Card>
    </div>
  );
}
