import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { ErrorState } from "@/components/ui/error-state";
import { Loader } from "@/components/ui/loader";
import { extractApiError } from "@/features/departments/lib/api-error";
import type { ReportFilterParams } from "@/types/reports";
import {
  useDocumentAnalyticsQuery,
  useHelpdeskAnalyticsQuery,
  useLeaveAnalyticsQuery,
  usePayrollAnalyticsQuery,
  useRecruitmentAnalyticsQuery,
} from "../hooks/use-reports";
import {
  formatCurrency,
  HorizontalBarBreakdownCard,
  ReportMetricCard,
  VerticalTrendChartCard,
} from "./report-visuals";

export function LeaveReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = useLeaveAnalyticsQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Leave Report"
        description={extractApiError(query.error, "Failed to load leave analytics.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <ReportMetricCard label="Total Requests" value={String(d.totalRequests)} subtext={`Pending: ${d.pendingCount}`} />
        <ReportMetricCard label="Approval Rate" value={`${d.approvalRatePercentage}%`} subtext={`Approved: ${d.approvedCount} | Rejected: ${d.rejectedCount}`} />
        <ReportMetricCard label="Approved Days" value={String(d.totalApprovedDays)} delta={d.approvedDaysComparison} deltaSuffix="d" />
        <ReportMetricCard label={`Allocated (${d.balanceYear})`} value={String(d.totalAllocatedDays)} subtext={`Remaining: ${d.totalRemainingDays}`} />
        <ReportMetricCard label="Balance Utilization" value={`${d.overallUtilizationPercentage}%`} subtext={`Used: ${d.totalUsedDays} days`} />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <VerticalTrendChartCard
          title="Leave Requests & Approvals Trend"
          description={d.metricDefinition}
          primaryLabel="Total Requests"
          secondaryLabel="Approved"
          points={d.trend.map((t) => ({
            label: t.period,
            primary: t.totalRequests,
            secondary: t.approvedCount,
            tooltip: `${t.period}: Total ${t.totalRequests}, Approved ${t.approvedCount} (${t.approvedDays} days)`,
          }))}
        />
        <HorizontalBarBreakdownCard title="Request Status Breakdown" items={d.byStatus} />
      </div>

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">Leave Type Utilization & Balances ({d.balanceYear})</CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {d.byLeaveType.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No leave data found for the selected filters.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Leave Type</th>
                  <th className="py-2 text-right">Requests</th>
                  <th className="py-2 text-right">Approved Days</th>
                  <th className="py-2 text-right">Allocated</th>
                  <th className="py-2 text-right">Used</th>
                  <th className="py-2 text-right">Remaining</th>
                  <th className="py-2 text-right">Utilization</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {d.byLeaveType.map((row) => (
                  <tr key={row.leaveTypeCode}>
                    <td className="py-2 font-medium">
                      {row.leaveTypeName} ({row.leaveTypeCode}){" "}
                      {!row.paid && <Badge variant="outline" className="ml-1 text-[10px]">Unpaid</Badge>}
                    </td>
                    <td className="py-2 text-right">{row.requestCount}</td>
                    <td className="py-2 text-right">{row.approvedDays}</td>
                    <td className="py-2 text-right">{row.balanceAllocatedDays}</td>
                    <td className="py-2 text-right">{row.balanceUsedDays}</td>
                    <td className="py-2 text-right">{row.balanceRemainingDays}</td>
                    <td className="py-2 text-right font-semibold">{row.utilizationPercentage}%</td>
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

export function PayrollReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = usePayrollAnalyticsQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Payroll Report"
        description={extractApiError(query.error, "Failed to load payroll analytics.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <ReportMetricCard label={d.personalPayslipsOnly ? "Published Payslips" : "Payroll Records"} value={String(d.recordsCount)} />
        <ReportMetricCard label="Gross Earnings" value={formatCurrency(d.totalGrossEarnings, d.currencyCode)} />
        <ReportMetricCard label="Total Deductions" value={formatCurrency(d.totalDeductions, d.currencyCode)} />
        <ReportMetricCard
          label="Total Net Pay"
          value={formatCurrency(d.totalNetPay, d.currencyCode)}
          moneyDelta={d.netPayComparison}
          currencyCode={d.currencyCode}
        />
        <ReportMetricCard
          label="Employer Contributions"
          value={formatCurrency(d.totalEmployerContributions, d.currencyCode)}
          subtext={`Avg net: ${formatCurrency(d.averageNetPay, d.currencyCode)}`}
        />
      </div>

      <VerticalTrendChartCard
        title="Payroll Gross vs Net Expense Trend"
        description={d.metricDefinition}
        primaryLabel="Gross Earnings"
        secondaryLabel="Net Pay"
        points={d.periodTrend.map((t) => ({
          label: t.period,
          primary: t.grossEarnings,
          secondary: t.netPay,
          tooltip: `${t.period}: Gross ${formatCurrency(t.grossEarnings, d.currencyCode)}, Net ${formatCurrency(t.netPay, d.currencyCode)} (${t.coveredEmployeesCount} records)`,
        }))}
      />

      {!d.personalPayslipsOnly && (
        <Card>
          <CardHeader className="pb-2">
            <CardTitle className="text-sm">Department Payroll Expenses</CardTitle>
          </CardHeader>
          <CardContent className="overflow-x-auto text-xs">
            {d.departmentExpenses.length === 0 ? (
              <p className="py-6 text-center text-muted-foreground">No payroll runs matched the selected period.</p>
            ) : (
              <table className="w-full text-left">
                <thead className="border-b text-muted-foreground">
                  <tr>
                    <th className="py-2">Department</th>
                    <th className="py-2 text-right">Records</th>
                    <th className="py-2 text-right">Gross</th>
                    <th className="py-2 text-right">Deductions</th>
                    <th className="py-2 text-right">Employer Contrib</th>
                    <th className="py-2 text-right">Net Pay</th>
                    <th className="py-2 text-right">Share</th>
                  </tr>
                </thead>
                <tbody className="divide-y">
                  {d.departmentExpenses.map((row) => (
                    <tr key={row.departmentName}>
                      <td className="py-2 font-medium">{row.departmentName}</td>
                      <td className="py-2 text-right">{row.employeeRecordsCount}</td>
                      <td className="py-2 text-right">{formatCurrency(row.grossEarnings, d.currencyCode)}</td>
                      <td className="py-2 text-right">{formatCurrency(row.totalDeductions, d.currencyCode)}</td>
                      <td className="py-2 text-right">{formatCurrency(row.employerContributions, d.currencyCode)}</td>
                      <td className="py-2 text-right font-semibold">{formatCurrency(row.netPay, d.currencyCode)}</td>
                      <td className="py-2 text-right">{row.netSharePercentage}%</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </CardContent>
        </Card>
      )}
    </div>
  );
}

export function RecruitmentReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = useRecruitmentAnalyticsQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Recruitment Report"
        description={extractApiError(query.error, "Failed to load recruitment analytics.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <ReportMetricCard label="Open Job Openings" value={String(d.openJobsCount)} subtext={`Vacancies: ${d.filledVacancies} / ${d.totalVacancies}`} />
        <ReportMetricCard label="Vacancy Fulfillment" value={`${d.vacancyFulfillmentPercentage}%`} />
        <ReportMetricCard label="Applications (Period)" value={String(d.totalApplications)} subtext={`Shortlisted: ${d.shortlistedCount} | Hired: ${d.hiredCount}`} />
        <ReportMetricCard label="Offer Acceptance" value={`${d.offerAcceptancePercentage}%`} subtext={`${d.acceptedOffersCount} / ${d.decidedOffersCount} decided`} />
        <ReportMetricCard
          label="Mean Time to Hire"
          value={d.averageTimeToHireDays !== null ? `${d.averageTimeToHireDays}d` : "N/A"}
          subtext={`Evaluated hires: ${d.timeToHireEvaluatedCount}`}
        />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <HorizontalBarBreakdownCard title="Recruitment Funnel Stages" description={d.metricDefinition} items={d.stageFunnel} />
        <HorizontalBarBreakdownCard title="Candidate Sources" items={d.sourceBreakdown} barClassName="bg-emerald-500" />
      </div>

      <VerticalTrendChartCard
        title="Applications vs Hires Trend"
        primaryLabel="Applications"
        secondaryLabel="Hires"
        points={d.hiringTrend.map((t) => ({
          label: t.period,
          primary: t.applicationsCount,
          secondary: t.hiredCount,
          tooltip: `${t.period}: ${t.applicationsCount} applications, ${t.hiredCount} hires`,
        }))}
      />

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">Department Hiring Pipeline</CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {d.departmentBreakdown.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No job openings matched filters.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Department</th>
                  <th className="py-2 text-right">Open Jobs</th>
                  <th className="py-2 text-right">Vacancies</th>
                  <th className="py-2 text-right">Filled</th>
                  <th className="py-2 text-right">Applications</th>
                  <th className="py-2 text-right">Hired</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {d.departmentBreakdown.map((row) => (
                  <tr key={row.departmentName}>
                    <td className="py-2 font-medium">{row.departmentName}</td>
                    <td className="py-2 text-right">{row.openJobs}</td>
                    <td className="py-2 text-right">{row.totalVacancies}</td>
                    <td className="py-2 text-right">{row.filledVacancies}</td>
                    <td className="py-2 text-right">{row.applicationsCount}</td>
                    <td className="py-2 text-right font-semibold">{row.hiredCount}</td>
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

export function DocumentsReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = useDocumentAnalyticsQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Documents Report"
        description={extractApiError(query.error, "Failed to load document analytics.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <ReportMetricCard label={d.personalDocumentsOnly ? "My Active Documents" : "Active Documents"} value={String(d.totalDocuments)} subtext={`Archived: ${d.archivedCount}`} />
        <ReportMetricCard label="Verified" value={String(d.verifiedCount)} subtext={`Pending: ${d.pendingVerificationCount}`} />
        <ReportMetricCard label="Expiring (30d)" value={String(d.expiringWithin30DaysCount)} subtext={`Expired: ${d.expiredCount}`} />
        <ReportMetricCard label="Rejected" value={String(d.rejectedCount)} subtext={`Overdue reqs: ${d.overdueRequestsCount}`} />
        <ReportMetricCard label="Mandatory Completeness" value={`${d.completenessPercentage}%`} subtext={`${d.mandatoryCategoriesCount} mandatory categories`} />
      </div>

      <HorizontalBarBreakdownCard title="Document Verification Status" description={d.metricDefinition} items={d.statusBreakdown} />

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">Category Compliance & Expiry Matrix</CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {d.categoryBreakdown.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No categorized documents found.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Category</th>
                  <th className="py-2">Type</th>
                  <th className="py-2 text-right">Total</th>
                  <th className="py-2 text-right">Verified</th>
                  <th className="py-2 text-right">Pending</th>
                  <th className="py-2 text-right">Expiring 30d</th>
                  <th className="py-2 text-right">Expired</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {d.categoryBreakdown.map((row) => (
                  <tr key={row.categoryCode}>
                    <td className="py-2 font-medium">
                      {row.categoryName} ({row.categoryCode})
                      {row.required && <Badge variant="outline" className="ml-1 text-[10px]">Mandatory</Badge>}
                    </td>
                    <td className="py-2">{row.categoryType}</td>
                    <td className="py-2 text-right">{row.totalCount}</td>
                    <td className="py-2 text-right text-emerald-600">{row.verifiedCount}</td>
                    <td className="py-2 text-right">{row.pendingCount}</td>
                    <td className="py-2 text-right text-amber-600">{row.expiringSoonCount}</td>
                    <td className="py-2 text-right text-rose-600">{row.expiredCount}</td>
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

export function HelpdeskReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = useHelpdeskAnalyticsQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Helpdesk Report"
        description={extractApiError(query.error, "Failed to load helpdesk analytics.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <ReportMetricCard
          label="Authorized Tickets"
          value={String(d.totalAuthorizedTickets)}
          subtext={`Active: ${d.openOrActiveTickets} | Overdue: ${d.activeOverdueTickets}`}
          delta={d.ticketVolumeComparison}
        />
        <ReportMetricCard
          label="First Response SLA"
          value={`${d.firstResponseCompliancePercentage}%`}
          subtext={`Avg ${d.averageFirstResponseMinutes}m (${d.firstResponseEvaluatedCount} eval)`}
        />
        <ReportMetricCard
          label="Resolution SLA"
          value={`${d.resolutionCompliancePercentage}%`}
          subtext={`Avg ${d.averageResolutionMinutes}m (${d.resolutionEvaluatedCount} eval)`}
        />
        <ReportMetricCard label="Resolved / Reopened" value={`${d.resolvedOrClosedTickets} / ${d.reopenedTickets}`} />
        <ReportMetricCard
          label="CSAT Rating"
          value={d.averageSatisfactionRating !== null ? `${d.averageSatisfactionRating}★` : "—"}
          subtext={`${d.feedbackCount} responses`}
        />
      </div>

      <Card>
        <CardHeader className="pb-1">
          <CardDescription className="text-xs">
            {d.metricDefinition} Excluded missing timestamps — First response: {d.firstResponseExcludedMissingCount}, Resolution: {d.resolutionExcludedMissingCount}.
          </CardDescription>
        </CardHeader>
      </Card>

      <div className="grid gap-4 lg:grid-cols-2">
        <VerticalTrendChartCard
          title="Ticket Volume Trend"
          primaryLabel="Created"
          secondaryLabel="Resolved"
          points={d.volumeTrend.map((t) => ({
            label: t.period,
            primary: t.createdCount,
            secondary: t.resolvedCount,
            tooltip: `${t.period}: Created ${t.createdCount}, Resolved ${t.resolvedCount}, Breached ${t.breachedCount}`,
          }))}
        />
        <HorizontalBarBreakdownCard title="Priority Distribution" items={d.priorityBreakdown} barClassName="bg-amber-500" />
      </div>

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">Authorized Category Breakdown</CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {d.categoryBreakdown.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No authorized helpdesk tickets found.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Category</th>
                  <th className="py-2 text-right">Total</th>
                  <th className="py-2 text-right">Active</th>
                  <th className="py-2 text-right">Resolved / Closed</th>
                  <th className="py-2 text-right">SLA Breached</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {d.categoryBreakdown.map((row) => (
                  <tr key={row.categoryCode}>
                    <td className="py-2 font-medium">{row.categoryName} ({row.categoryCode})</td>
                    <td className="py-2 text-right">{row.totalCount}</td>
                    <td className="py-2 text-right">{row.activeCount}</td>
                    <td className="py-2 text-right text-emerald-600">{row.resolvedOrClosedCount}</td>
                    <td className="py-2 text-right text-rose-600">{row.breachedCount}</td>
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
