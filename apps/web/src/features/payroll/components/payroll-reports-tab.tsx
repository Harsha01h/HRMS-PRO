import { useState } from "react";
import { BarChart3, Download } from "lucide-react";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import { EmptyState } from "@/components/ui/empty-state";
import { payrollApi } from "@/features/payroll/api/payroll-api";
import {
  useDepartmentReportQuery,
  useMonthlyTrendReportQuery,
  usePayrollRunsQuery,
  useSummaryReportQuery,
} from "@/features/payroll/hooks/use-payroll";
import {
  formatCurrency,
  formatPayrollPeriod,
  getRunStatusVariant,
  triggerBlobDownload,
} from "@/features/payroll/lib/payroll-format";
import type { DepartmentPayrollReport, MonthlyPayrollReport } from "@/types/payroll";

export function PayrollReportsTab() {
  const { data: runs = [] } = usePayrollRunsQuery(true);
  const [selectedRunId, setSelectedRunId] = useState<string>("");
  const effectiveRunId = selectedRunId || runs[0]?.id || null;

  const summaryQuery = useSummaryReportQuery(effectiveRunId);
  const deptQuery = useDepartmentReportQuery(effectiveRunId);
  const monthlyQuery = useMonthlyTrendReportQuery(true);

  const deptColumns: DataGridColumn<DepartmentPayrollReport>[] = [
    { key: "dept", header: "Department", render: (r) => <span className="font-semibold">{r.departmentName}</span> },
    { key: "count", header: "Headcount", render: (r) => <span>{r.employeeCount}</span> },
    {
      key: "gross",
      header: "Gross Earnings",
      render: (r) => <span>{formatCurrency(r.totalGrossEarnings, summaryQuery.data?.currencyCode)}</span>,
    },
    {
      key: "ded",
      header: "Deductions",
      render: (r) => <span>{formatCurrency(r.totalDeductions, summaryQuery.data?.currencyCode)}</span>,
    },
    {
      key: "empr",
      header: "Employer Contribs",
      render: (r) => <span>{formatCurrency(r.totalEmployerContributions, summaryQuery.data?.currencyCode)}</span>,
    },
    {
      key: "net",
      header: "Net Pay",
      render: (r) => <span className="font-bold">{formatCurrency(r.totalNetPay, summaryQuery.data?.currencyCode)}</span>,
    },
  ];

  const monthlyColumns: DataGridColumn<MonthlyPayrollReport>[] = [
    {
      key: "period",
      header: "Period",
      render: (r) => (
        <span className="font-semibold">{formatPayrollPeriod(r.payrollMonth, r.payrollYear)}</span>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (r) => <Badge variant={getRunStatusVariant(r.status)}>{r.status}</Badge>,
    },
    { key: "emps", header: "Employees", render: (r) => <span>{r.totalEmployees}</span> },
    {
      key: "gross",
      header: "Gross",
      render: (r) => <span>{formatCurrency(r.totalGrossEarnings, r.currencyCode)}</span>,
    },
    {
      key: "net",
      header: "Net Payout",
      render: (r) => <span className="font-bold">{formatCurrency(r.totalNetPay, r.currencyCode)}</span>,
    },
  ];

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Payroll Reports & Department Cost Allocation</CardTitle>
              <CardDescription>Audited register totals by run, department, and monthly history.</CardDescription>
            </div>
            <div className="flex items-center gap-2">
              {runs.length > 0 ? (
                <select
                  className="flex h-9 rounded-lg border border-input bg-background px-3 text-sm"
                  value={effectiveRunId ?? ""}
                  onChange={(e) => setSelectedRunId(e.target.value)}
                >
                  {runs.map((r) => (
                    <option key={r.id} value={r.id}>
                      {formatPayrollPeriod(r.payrollMonth, r.payrollYear)} ({r.status})
                    </option>
                  ))}
                </select>
              ) : null}
              {effectiveRunId ? (
                <Button
                  size="sm"
                  variant="outline"
                  onClick={async () => {
                    const blob = await payrollApi.exportCsv(effectiveRunId);
                    triggerBlobDownload(blob, `payroll-report-${effectiveRunId}.csv`);
                  }}
                >
                  <Download className="mr-1.5 h-3.5 w-3.5" />
                  Export CSV
                </Button>
              ) : null}
            </div>
          </div>
        </CardHeader>
        <CardContent>
          {summaryQuery.data ? (
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Gross Earnings</div>
                <div className="mt-1 text-xl font-bold">
                  {formatCurrency(summaryQuery.data.totalGrossEarnings, summaryQuery.data.currencyCode)}
                </div>
              </div>
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Total Deductions</div>
                <div className="mt-1 text-xl font-bold">
                  {formatCurrency(summaryQuery.data.totalDeductions, summaryQuery.data.currencyCode)}
                </div>
              </div>
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Total Net Pay</div>
                <div className="mt-1 text-xl font-bold text-primary">
                  {formatCurrency(summaryQuery.data.totalNetPay, summaryQuery.data.currencyCode)}
                </div>
              </div>
              <div className="rounded-xl border border-border p-4">
                <div className="text-xs text-muted-foreground">Total LOP / Paid Leave</div>
                <div className="mt-1 text-xl font-bold">
                  {summaryQuery.data.totalLopDays}d / {summaryQuery.data.totalPaidLeaveDays}d
                </div>
              </div>
            </div>
          ) : (
            <EmptyState
              description="Run a payroll period to unlock summary and department reports."
              icon={BarChart3}
              title="No payroll reports yet"
            />
          )}
        </CardContent>
      </Card>

      {effectiveRunId ? (
        <Card>
          <CardHeader>
            <CardTitle>Department Breakdown</CardTitle>
          </CardHeader>
          <CardContent>
            <DataGrid
              columns={deptColumns}
              emptyState={
                <EmptyState
                  description="No department records in selected run."
                  icon={BarChart3}
                  title="Empty breakdown"
                />
              }
              getRowKey={(r) => r.departmentName}
              rows={deptQuery.data ?? []}
            />
          </CardContent>
        </Card>
      ) : null}

      <Card>
        <CardHeader>
          <CardTitle>Monthly Payroll History</CardTitle>
        </CardHeader>
        <CardContent>
          <DataGrid
            columns={monthlyColumns}
            emptyState={
              <EmptyState
                description="No active monthly payroll cycles recorded yet."
                icon={BarChart3}
                title="No history"
              />
            }
            getRowKey={(r) => r.payrollRunId}
            rows={monthlyQuery.data ?? []}
          />
        </CardContent>
      </Card>
    </div>
  );
}
