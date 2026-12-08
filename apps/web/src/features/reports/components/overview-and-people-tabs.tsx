import { useNavigate } from "react-router-dom";
import { AlertCircle } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { ErrorState } from "@/components/ui/error-state";
import { Loader } from "@/components/ui/loader";
import { extractApiError } from "@/features/departments/lib/api-error";
import type { ExecutiveReportType, ReportFilterParams } from "@/types/reports";
import {
  useAttendanceAnalyticsQuery,
  useDepartmentReportQuery,
  useExecutiveOverviewQuery,
  useWorkforceReportQuery,
} from "../hooks/use-reports";
import {
  formatCurrency,
  HorizontalBarBreakdownCard,
  ReportMetricCard,
  VerticalTrendChartCard,
} from "./report-visuals";

export function ExecutiveOverviewTab({
  filters,
  allowedReports,
  onSelectTab,
}: {
  filters: ReportFilterParams;
  allowedReports: ExecutiveReportType[];
  onSelectTab: (tab: ExecutiveReportType) => void;
}) {
  const navigate = useNavigate();
  const query = useExecutiveOverviewQuery(filters);

  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Executive Overview"
        description={extractApiError(query.error, "Failed to aggregate executive overview metrics.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  const isPersonal = d.scopeMode === "PERSONAL";
  const isAdmin = d.scopeMode === "ORGANIZATION" || d.scopeMode === "HR_ORGANIZATION";

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {d.activeHeadcount !== null && (
          <ReportMetricCard
            label="Active Headcount"
            value={String(d.activeHeadcount)}
            subtext={`Attrition in period: ${d.attritionRatePercentage ?? 0}%`}
            onDrillDown={() => (isAdmin ? navigate("/employees") : onSelectTab("WORKFORCE"))}
            drillDownLabel={isAdmin ? "Employees" : "Workforce report"}
          />
        )}

        {d.activeDepartmentsCount !== null && (
          <ReportMetricCard
            label="Active Departments"
            value={String(d.activeDepartmentsCount)}
            subtext="Within authorized organizational scope"
            onDrillDown={() =>
              isAdmin ? navigate("/departments") : onSelectTab("DEPARTMENTS")
            }
            drillDownLabel={isAdmin ? "Departments" : "Dept report"}
          />
        )}

        <ReportMetricCard
          label="Attendance Rate"
          value={`${d.attendanceRatePercentage}%`}
          subtext={`Avg ${d.averageWorkingHoursPerShift}h / worked shift`}
          delta={d.attendanceComparison}
          deltaSuffix="%"
          onDrillDown={() => navigate("/attendance")}
          drillDownLabel="Attendance"
        />

        <ReportMetricCard
          label="Leave Utilization"
          value={`${d.leaveUtilizationPercentage}%`}
          subtext={`Approved days in period: ${d.approvedLeaveDays}`}
          delta={d.approvedLeaveComparison}
          deltaSuffix="d"
          onDrillDown={() =>
            navigate(d.scopeMode === "REPORTING_TEAM" ? "/leave-approval" : "/leave")
          }
          drillDownLabel="Leave workspace"
        />

        {d.totalNetPay !== null && (
          <ReportMetricCard
            label={isPersonal ? "Published Net Payslips" : "Total Net Payroll"}
            value={formatCurrency(d.totalNetPay, d.currencyCode ?? "INR")}
            subtext={`Gross: ${formatCurrency(d.totalGrossEarnings, d.currencyCode ?? "INR")}`}
            moneyDelta={d.netPayrollComparison}
            currencyCode={d.currencyCode}
            onDrillDown={() => navigate("/payroll")}
            drillDownLabel="Payroll"
          />
        )}

        {d.vacancyFulfillmentPercentage !== null && (
          <ReportMetricCard
            label="Vacancy Fulfillment"
            value={`${d.vacancyFulfillmentPercentage}%`}
            subtext={`Offer acceptance rate: ${d.offerAcceptancePercentage ?? 0}%`}
            onDrillDown={() => navigate("/recruitment")}
            drillDownLabel="Recruitment"
          />
        )}

        {d.documentCompletenessPercentage !== null && (
          <ReportMetricCard
            label="Document Completeness"
            value={`${d.documentCompletenessPercentage}%`}
            subtext={`Expiring within 30d: ${d.expiringDocumentsCount ?? 0}`}
            onDrillDown={() => navigate("/documents")}
            drillDownLabel="Documents"
          />
        )}

        <ReportMetricCard
          label="Helpdesk Resolution SLA"
          value={`${d.helpdeskSlaCompliancePercentage}%`}
          subtext={
            d.helpdeskAverageCsat !== null
              ? `Average CSAT: ${d.helpdeskAverageCsat} / 5`
              : "No CSAT feedback submitted yet"
          }
          delta={d.helpdeskVolumeComparison}
          deltaSuffix=" tkt"
          onDrillDown={() => navigate("/helpdesk")}
          drillDownLabel="Helpdesk"
        />
      </div>

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="flex items-center gap-2 text-sm">
            <AlertCircle className="h-4 w-4 text-primary" /> Authorized Metric Formulas & Denominators
          </CardTitle>
          <CardDescription className="text-xs">
            All metrics calculate directly over verified database records within your {d.scopeLabel}.
          </CardDescription>
        </CardHeader>
        <CardContent className="grid gap-2 text-xs md:grid-cols-2">
          {Object.entries(d.metricDefinitions).map(([domain, def]) => (
            <div key={domain} className="rounded-md border bg-muted/20 p-2.5">
              <div className="mb-0.5 flex items-center gap-1.5 font-semibold uppercase tracking-wide text-primary">
                <Badge variant="outline" className="text-[10px]">{domain}</Badge>
                {allowedReports.includes(domain.toUpperCase() as ExecutiveReportType) && (
                  <button
                    type="button"
                    onClick={() => onSelectTab(domain.toUpperCase() as ExecutiveReportType)}
                    className="ml-auto text-[11px] font-medium text-muted-foreground hover:text-foreground hover:underline"
                  >
                    View detail →
                  </button>
                )}
              </div>
              <p className="text-muted-foreground">{def}</p>
            </div>
          ))}
        </CardContent>
      </Card>
    </div>
  );
}

export function WorkforceReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = useWorkforceReportQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Workforce Report"
        description={extractApiError(query.error, "Failed to load workforce report.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <ReportMetricCard label="Total Employees (Scope)" value={String(d.totalHeadcount)} subtext={`Active: ${d.activeCount}`} />
        <ReportMetricCard label="Joined in Period" value={String(d.joinedInPeriod)} delta={d.joiningComparison} deltaSuffix=" hires" />
        <ReportMetricCard label="Exits in Period" value={String(d.exitedInPeriod)} subtext={`Terminated: ${d.terminatedCount}`} />
        <ReportMetricCard label="Attrition Rate" value={`${d.attritionRatePercentage}%`} subtext={`Avg headcount denom: ${d.averageHeadcountDenominator}`} />
        <ReportMetricCard label="On Leave / Inactive" value={`${d.onLeaveCount} / ${d.inactiveCount}`} />
      </div>

      <VerticalTrendChartCard
        title="Joining vs Exit Trend"
        description={d.metricDefinition}
        primaryLabel="Joined"
        secondaryLabel="Exited"
        points={d.trend.map((t) => ({
          label: t.period,
          primary: t.joinedCount,
          secondary: t.exitedCount,
          tooltip: `${t.period}: Joined ${t.joinedCount}, Exited ${t.exitedCount}, Net Headcount ${t.cumulativeHeadcount}`,
        }))}
      />

      <div className="grid gap-4 md:grid-cols-2">
        <HorizontalBarBreakdownCard title="Employment Status Distribution" items={d.byStatus} barClassName="bg-primary" />
        <HorizontalBarBreakdownCard title="Employment Type Breakdown" items={d.byEmploymentType} barClassName="bg-emerald-500" />
      </div>

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">Department Headcount Breakdown</CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {d.departmentBreakdown.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No workforce rows in selected filters.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Department</th>
                  <th className="py-2 text-right">Total</th>
                  <th className="py-2 text-right">Active</th>
                  <th className="py-2 text-right">On Leave</th>
                  <th className="py-2 text-right">Inactive</th>
                  <th className="py-2 text-right">Terminated</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {d.departmentBreakdown.map((row) => (
                  <tr key={row.departmentCode}>
                    <td className="py-2 font-medium">{row.departmentName} ({row.departmentCode})</td>
                    <td className="py-2 text-right font-semibold">{row.totalCount}</td>
                    <td className="py-2 text-right">{row.activeCount}</td>
                    <td className="py-2 text-right">{row.onLeaveCount}</td>
                    <td className="py-2 text-right">{row.inactiveCount}</td>
                    <td className="py-2 text-right">{row.terminatedCount}</td>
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

export function DepartmentReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = useDepartmentReportQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Department Report"
        description={extractApiError(query.error, "Failed to load department report.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <ReportMetricCard label="Departments in Scope" value={String(d.totalDepartments)} />
        <ReportMetricCard label="Active Departments" value={String(d.activeDepartments)} />
        <ReportMetricCard label="Inactive Departments" value={String(d.inactiveDepartments)} />
        <ReportMetricCard label="Scoped Employees" value={String(d.totalEmployeesInScope)} />
      </div>

      <HorizontalBarBreakdownCard
        title="Headcount Share by Department"
        description={d.metricDefinition}
        items={d.departments.map((dept) => ({
          label: `${dept.departmentName} (${dept.departmentCode})`,
          count: dept.totalEmployees,
          percentage: dept.headcountSharePercentage,
        }))}
      />

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">Department Roster & Period Growth</CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {d.departments.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No departments matched filter criteria.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Department</th>
                  <th className="py-2">Head</th>
                  <th className="py-2">Status</th>
                  <th className="py-2 text-right">Total</th>
                  <th className="py-2 text-right">Active</th>
                  <th className="py-2 text-right">Joined</th>
                  <th className="py-2 text-right">Share</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {d.departments.map((row) => (
                  <tr key={row.departmentId}>
                    <td className="py-2 font-medium">{row.departmentName} ({row.departmentCode})</td>
                    <td className="py-2">{row.headName ?? "Unassigned"}</td>
                    <td className="py-2">
                      <Badge variant={row.status === "ACTIVE" ? "success" : "outline"}>{row.status}</Badge>
                    </td>
                    <td className="py-2 text-right font-semibold">{row.totalEmployees}</td>
                    <td className="py-2 text-right">{row.activeEmployees}</td>
                    <td className="py-2 text-right">{row.joinedInPeriod}</td>
                    <td className="py-2 text-right">{row.headcountSharePercentage}%</td>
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

export function AttendanceReportTab({ filters }: { filters: ReportFilterParams }) {
  const query = useAttendanceAnalyticsQuery(filters);
  if (query.isLoading) return <Loader />;
  if (query.isError) {
    return (
      <ErrorState
        title="Unable to load Attendance Report"
        description={extractApiError(query.error, "Failed to load attendance report.").message}
      />
    );
  }
  const d = query.data;
  if (!d) return null;

  return (
    <div className="space-y-6">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <ReportMetricCard label="Attendance Rate" value={`${d.attendanceRatePercentage}%`} delta={d.attendanceRateComparison} deltaSuffix="%" />
        <ReportMetricCard label="Punctuality Rate" value={`${d.punctualityRatePercentage}%`} subtext={`On-time: ${d.presentCount} | Late: ${d.lateCount}`} />
        <ReportMetricCard label="Absences / Half-Days" value={`${d.absentCount} / ${d.halfDayCount}`} subtext={`On Leave logs: ${d.onLeaveCount}`} />
        <ReportMetricCard label="Total Working Hours" value={`${d.totalWorkingHours}h`} />
        <ReportMetricCard label="Avg Shift Hours" value={`${d.averageWorkingHoursPerShift}h`} subtext={`Countable days: ${d.countableDays}`} />
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <VerticalTrendChartCard
          title="Attendance Volume Trend"
          description={d.metricDefinition}
          primaryLabel="Present & Late"
          secondaryLabel="Absent"
          points={d.trend.map((t) => ({
            label: t.period,
            primary: t.presentCount + t.lateCount + t.halfDayCount,
            secondary: t.absentCount,
            tooltip: `${t.period}: Attendance ${t.attendanceRatePercentage}% (${t.workingHours}h logged)`,
          }))}
        />
        <HorizontalBarBreakdownCard title="Attendance Status Mix" items={d.statusBreakdown} barClassName="bg-emerald-500" />
      </div>

      <Card>
        <CardHeader className="pb-2">
          <CardTitle className="text-sm">Department Attendance Summary</CardTitle>
        </CardHeader>
        <CardContent className="overflow-x-auto text-xs">
          {d.departmentBreakdown.length === 0 ? (
            <p className="py-6 text-center text-muted-foreground">No attendance records logged in this period.</p>
          ) : (
            <table className="w-full text-left">
              <thead className="border-b text-muted-foreground">
                <tr>
                  <th className="py-2">Department</th>
                  <th className="py-2 text-right">Records</th>
                  <th className="py-2 text-right">Present</th>
                  <th className="py-2 text-right">Late</th>
                  <th className="py-2 text-right">Absent</th>
                  <th className="py-2 text-right">Hours</th>
                  <th className="py-2 text-right">Rate</th>
                </tr>
              </thead>
              <tbody className="divide-y">
                {d.departmentBreakdown.map((r) => (
                  <tr key={r.departmentName}>
                    <td className="py-2 font-medium">{r.departmentName}</td>
                    <td className="py-2 text-right">{r.totalRecords}</td>
                    <td className="py-2 text-right">{r.presentCount}</td>
                    <td className="py-2 text-right">{r.lateCount}</td>
                    <td className="py-2 text-right text-rose-600">{r.absentCount}</td>
                    <td className="py-2 text-right">{r.workingHours}h</td>
                    <td className="py-2 text-right font-semibold">{r.attendanceRatePercentage}%</td>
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
