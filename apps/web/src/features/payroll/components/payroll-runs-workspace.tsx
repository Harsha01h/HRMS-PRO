import { useState } from "react";
import {
  AlertTriangle,
  CheckCircle2,
  Download,
  Lock,
  Play,
  Plus,
  RefreshCw,
  Send,
  Settings,
  XCircle,
} from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { DataGrid, type DataGridColumn } from "@/components/ui/data-grid";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import { EmptyState } from "@/components/ui/empty-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Pagination } from "@/components/ui/pagination";
import { SearchInput } from "@/components/ui/search-input";
import { extractApiError } from "@/features/departments/lib/api-error";
import { payrollApi } from "@/features/payroll/api/payroll-api";
import {
  useAddAdjustmentMutation,
  useInitiatePayrollRunMutation,
  usePayrollPolicyQuery,
  usePayrollRunActionMutation,
  usePayrollRunsQuery,
  useRecordDetailQuery,
  useRunPayslipsQuery,
  useRunRecordsQuery,
  useUpdatePayrollPolicyMutation,
} from "@/features/payroll/hooks/use-payroll";
import {
  formatCurrency,
  formatPayrollPeriod,
  getPayslipStatusVariant,
  getRecordStatusVariant,
  getRunStatusVariant,
  triggerBlobDownload,
} from "@/features/payroll/lib/payroll-format";
import type { PayrollRecordItem, PayrollRecordStatus, PayrollRunItem, ProrationBasis } from "@/types/payroll";

export function PayrollRunsWorkspace({ isSuperAdmin }: { isSuperAdmin: boolean }) {
  const now = new Date();
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [year, setYear] = useState(now.getFullYear());
  const [notes, setNotes] = useState("");
  const [selectedRunId, setSelectedRunId] = useState<string | null>(null);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<PayrollRecordStatus | "ALL">("ALL");
  const [page, setPage] = useState(0);

  const [detailRecordId, setDetailRecordId] = useState<string | null>(null);
  const [adjType, setAdjType] = useState<"EARNING" | "DEDUCTION">("EARNING");
  const [adjLabel, setAdjLabel] = useState("");
  const [adjAmount, setAdjAmount] = useState("");
  const [adjReason, setAdjReason] = useState("");

  const [policyOpen, setPolicyOpen] = useState(false);

  const runsQuery = usePayrollRunsQuery(true);
  const policyQuery = usePayrollPolicyQuery(true);
  const updatePolicyMutation = useUpdatePayrollPolicyMutation();
  const initiateMutation = useInitiatePayrollRunMutation();
  const runActionMutation = usePayrollRunActionMutation();

  const runs = runsQuery.data ?? [];
  const activeRun: PayrollRunItem | null =
    runs.find((r) => r.id === selectedRunId) ?? runs[0] ?? null;

  const recordsQuery = useRunRecordsQuery(activeRun?.id ?? null, {
    search,
    status: statusFilter === "ALL" ? undefined : statusFilter,
    page,
    size: 10,
  });
  const detailQuery = useRecordDetailQuery(detailRecordId);
  const addAdjMutation = useAddAdjustmentMutation();
  const runPayslipsQuery = useRunPayslipsQuery(
    activeRun?.status === "FINALIZED" ? activeRun.id : null,
  );

  async function handleInitiate(e: React.FormEvent) {
    e.preventDefault();
    try {
      const created = await initiateMutation.mutateAsync({ month, year, notes });
      setSelectedRunId(created.id);
      setNotes("");
      toast.success(`Calculated payroll run for ${formatPayrollPeriod(month, year)}.`);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to initiate payroll run.").message);
    }
  }

  async function handleRunAction(
    runId: string,
    action: "recalculate" | "approve" | "finalize" | "publish" | "cancel",
    successMsg: string,
  ) {
    try {
      await runActionMutation.mutateAsync({ runId, action });
      toast.success(successMsg);
    } catch (err) {
      toast.error(extractApiError(err, `Failed to ${action} payroll run.`).message);
    }
  }

  async function handleExportCsv(runId: string) {
    try {
      const blob = await payrollApi.exportCsv(runId);
      triggerBlobDownload(blob, `payroll-run-${runId}.csv`);
      toast.success("CSV exported.");
    } catch (err) {
      toast.error(extractApiError(err, "Failed to export CSV.").message);
    }
  }

  async function handleAddAdjustment(e: React.FormEvent) {
    e.preventDefault();
    if (!detailRecordId) return;
    try {
      await addAdjMutation.mutateAsync({
        recordId: detailRecordId,
        payload: {
          adjustmentType: adjType,
          label: adjLabel,
          amount: Number(adjAmount),
          reason: adjReason,
        },
      });
      setAdjLabel("");
      setAdjAmount("");
      setAdjReason("");
      toast.success("Adjustment applied to payroll record.");
    } catch (err) {
      toast.error(extractApiError(err, "Failed to add adjustment.").message);
    }
  }

  const recordColumns: DataGridColumn<PayrollRecordItem>[] = [
    {
      key: "emp",
      header: "Employee",
      render: (r) => (
        <div>
          <div className="font-semibold text-foreground">{r.employeeName}</div>
          <div className="text-xs text-muted-foreground">
            {r.employeeCode} • {r.departmentName}
          </div>
        </div>
      ),
    },
    {
      key: "days",
      header: "Payable / LOP",
      render: (r) => (
        <div className="text-xs">
          <div className="font-semibold text-foreground">
            {r.payableDays} / {r.totalDaysInBasis} d
          </div>
          <div className="text-muted-foreground">
            LOP: {r.lopDays}d • Paid Lv: {r.paidLeaveDays}d
          </div>
        </div>
      ),
    },
    {
      key: "gross",
      header: "Earnings",
      render: (r) => (
        <span className="font-medium text-foreground">
          {formatCurrency(r.totalEarnings, r.currencyCode)}
        </span>
      ),
    },
    {
      key: "deductions",
      header: "Deductions",
      render: (r) => (
        <span className="text-muted-foreground">
          {formatCurrency(r.totalDeductions, r.currencyCode)}
        </span>
      ),
    },
    {
      key: "net",
      header: "Net Pay",
      render: (r) => (
        <span className="font-bold text-foreground">
          {formatCurrency(r.netPay, r.currencyCode)}
        </span>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (r) => (
        <div className="space-y-1">
          <Badge variant={getRecordStatusVariant(r.status)}>{r.status}</Badge>
          {r.warningMessage ? (
            <div className="max-w-[200px] text-[11px] text-danger">{r.warningMessage}</div>
          ) : null}
        </div>
      ),
    },
    {
      key: "actions",
      header: "Inspect",
      render: (r) => (
        <Button size="sm" variant="outline" onClick={() => setDetailRecordId(r.id)}>
          Breakdown
        </Button>
      ),
    },
  ];

  const [policyForm, setPolicyForm] = useState({
    currencyCode: policyQuery.data?.currencyCode ?? "INR",
    prorationBasis: (policyQuery.data?.prorationBasis ?? "CALENDAR_DAYS") as ProrationBasis,
    treatMissingAttendanceAsAbsent: policyQuery.data?.treatMissingAttendanceAsAbsent ?? false,
    autoPublishPayslipsOnFinalize: policyQuery.data?.autoPublishPayslipsOnFinalize ?? true,
    companyDisplayName: policyQuery.data?.companyDisplayName ?? "HRMS Pro",
  });

  function openPolicyDialog() {
    if (policyQuery.data) {
      setPolicyForm({
        currencyCode: policyQuery.data.currencyCode,
        prorationBasis: policyQuery.data.prorationBasis,
        treatMissingAttendanceAsAbsent: policyQuery.data.treatMissingAttendanceAsAbsent,
        autoPublishPayslipsOnFinalize: policyQuery.data.autoPublishPayslipsOnFinalize,
        companyDisplayName: policyQuery.data.companyDisplayName,
      });
    }
    setPolicyOpen(true);
  }

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Prepare & Run Payroll</CardTitle>
              <CardDescription>
                Select a pay period to calculate deterministic earnings, deductions, attendance LOP, and leave integration.
                {policyQuery.data
                  ? ` Active policy: ${policyQuery.data.prorationBasis} • ${policyQuery.data.currencyCode}`
                  : ""}
              </CardDescription>
            </div>
            {isSuperAdmin ? (
              <Button size="sm" variant="outline" onClick={openPolicyDialog}>
                <Settings className="mr-1.5 h-3.5 w-3.5" />
                Payroll Policy
              </Button>
            ) : null}
          </div>
        </CardHeader>
        <CardContent>
          <form className="flex flex-wrap items-end gap-3" onSubmit={handleInitiate}>
            <div>
              <Label htmlFor="run-month">Month</Label>
              <select
                id="run-month"
                className="mt-1 flex h-10 w-36 rounded-lg border border-input bg-background px-3 text-sm"
                value={month}
                onChange={(e) => setMonth(Number(e.target.value))}
              >
                {Array.from({ length: 12 }, (_, idx) => idx + 1).map((m) => (
                  <option key={m} value={m}>
                    {formatPayrollPeriod(m, year).split(" ")[0]}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <Label htmlFor="run-year">Year</Label>
              <Input
                id="run-year"
                className="mt-1 w-28"
                max="2100"
                min="2020"
                type="number"
                value={year}
                onChange={(e) => setYear(Number(e.target.value))}
              />
            </div>
            <div className="min-w-[220px] flex-1">
              <Label htmlFor="run-notes">Run Notes (optional)</Label>
              <Input
                id="run-notes"
                className="mt-1"
                placeholder="e.g. Monthly payroll cycle"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
              />
            </div>
            <Button disabled={initiateMutation.isPending} type="submit">
              <Play className="mr-1.5 h-4 w-4" />
              {initiateMutation.isPending ? "Calculating..." : "Calculate Payroll Run"}
            </Button>
          </form>
        </CardContent>
      </Card>

      {runs.length > 0 ? (
        <Card>
          <CardHeader>
            <CardTitle>Payroll Run History</CardTitle>
            <CardDescription>Select a run below to review records, apply pre-approval adjustments, or advance workflow stages.</CardDescription>
          </CardHeader>
          <CardContent>
            <div className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
              {runs.map((run) => {
                const selected = activeRun?.id === run.id;
                return (
                  <button
                    key={run.id}
                    type="button"
                    onClick={() => {
                      setSelectedRunId(run.id);
                      setPage(0);
                    }}
                    className={`rounded-xl border p-4 text-left transition ${
                      selected
                        ? "border-primary bg-primary/5 ring-1 ring-primary"
                        : "border-border hover:border-primary/40"
                    }`}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-foreground">
                        {formatPayrollPeriod(run.payrollMonth, run.payrollYear)}
                      </span>
                      <Badge variant={getRunStatusVariant(run.status)}>{run.status}</Badge>
                    </div>
                    <div className="mt-2 text-lg font-bold text-foreground">
                      {formatCurrency(run.totalNetPay, run.currencyCode)}
                    </div>
                    <div className="mt-1 text-xs text-muted-foreground">
                      {run.totalEmployees} employee(s) • Gross {formatCurrency(run.totalGrossEarnings, run.currencyCode)}
                      {run.flaggedEmployees > 0 ? ` • ${run.flaggedEmployees} flagged` : ""}
                    </div>
                  </button>
                );
              })}
            </div>
          </CardContent>
        </Card>
      ) : null}

      {activeRun ? (
        <Card>
          <CardHeader>
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <div className="flex items-center gap-2">
                  <CardTitle>
                    {formatPayrollPeriod(activeRun.payrollMonth, activeRun.payrollYear)} Payroll
                  </CardTitle>
                  <Badge variant={getRunStatusVariant(activeRun.status)}>{activeRun.status}</Badge>
                </div>
                <CardDescription className="mt-1">
                  Period: {activeRun.periodStart} to {activeRun.periodEnd} • Basis: {activeRun.prorationBasis} •{" "}
                  {activeRun.totalEmployees} Employees • Employer Contribs:{" "}
                  {formatCurrency(activeRun.totalEmployerContributions, activeRun.currencyCode)}
                </CardDescription>
                {activeRun.flaggedEmployees > 0 ? (
                  <div className="mt-2 inline-flex items-center gap-1.5 rounded-lg bg-danger/10 px-2.5 py-1 text-xs font-medium text-danger">
                    <AlertTriangle className="h-3.5 w-3.5" />
                    {activeRun.flaggedEmployees} flagged record(s) block approval until resolved.
                  </div>
                ) : null}
              </div>

              <div className="flex flex-wrap items-center gap-2">
                {activeRun.status === "DRAFT" || activeRun.status === "CALCULATED" ? (
                  <Button
                    size="sm"
                    variant="outline"
                    disabled={runActionMutation.isPending}
                    onClick={() =>
                      handleRunAction(activeRun.id, "recalculate", "Payroll run recalculated.")
                    }
                  >
                    <RefreshCw className="mr-1.5 h-3.5 w-3.5" />
                    Recalculate
                  </Button>
                ) : null}

                {isSuperAdmin && activeRun.status === "CALCULATED" ? (
                  <Button
                    size="sm"
                    variant="primary"
                    disabled={runActionMutation.isPending || activeRun.flaggedEmployees > 0}
                    onClick={() =>
                      handleRunAction(activeRun.id, "approve", "Payroll run approved by Super Admin.")
                    }
                  >
                    <CheckCircle2 className="mr-1.5 h-3.5 w-3.5" />
                    Approve Payroll
                  </Button>
                ) : null}

                {isSuperAdmin && activeRun.status === "APPROVED" ? (
                  <Button
                    size="sm"
                    variant="primary"
                    disabled={runActionMutation.isPending || activeRun.flaggedEmployees > 0}
                    onClick={() =>
                      handleRunAction(activeRun.id, "finalize", "Payroll run finalized and locked.")
                    }
                  >
                    <Lock className="mr-1.5 h-3.5 w-3.5" />
                    Finalize & Lock
                  </Button>
                ) : null}

                {isSuperAdmin &&
                activeRun.status === "FINALIZED" &&
                activeRun.publishedPayslipsCount < activeRun.totalEmployees ? (
                  <Button
                    size="sm"
                    variant="secondary"
                    disabled={runActionMutation.isPending}
                    onClick={() =>
                      handleRunAction(activeRun.id, "publish", "Payslips published to employees.")
                    }
                  >
                    <Send className="mr-1.5 h-3.5 w-3.5" />
                    Publish Payslips
                  </Button>
                ) : null}

                {(activeRun.status === "DRAFT" ||
                  activeRun.status === "CALCULATED" ||
                  activeRun.status === "APPROVED") ? (
                  <Button
                    size="sm"
                    variant="danger"
                    disabled={runActionMutation.isPending}
                    onClick={() =>
                      handleRunAction(activeRun.id, "cancel", "Payroll run cancelled.")
                    }
                  >
                    <XCircle className="mr-1.5 h-3.5 w-3.5" />
                    Cancel Run
                  </Button>
                ) : null}

                <Button size="sm" variant="outline" onClick={() => handleExportCsv(activeRun.id)}>
                  <Download className="mr-1.5 h-3.5 w-3.5" />
                  Export CSV
                </Button>
              </div>
            </div>
            {!isSuperAdmin && (activeRun.status === "CALCULATED" || activeRun.status === "APPROVED") ? (
              <p className="text-xs text-muted-foreground">
                Separation of duties: only a Super Admin can approve or finalize this payroll run.
              </p>
            ) : null}
          </CardHeader>

          <CardContent className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <SearchInput
                className="w-full sm:w-72"
                placeholder="Search employee name, code, dept..."
                value={search}
                onChange={(e) => {
                  setSearch(e.target.value);
                  setPage(0);
                }}
              />
              <div className="flex items-center gap-2">
                {(["ALL", "CALCULATED", "FLAGGED", "LOCKED"] as const).map((st) => (
                  <Button
                    key={st}
                    size="sm"
                    variant={statusFilter === st ? "primary" : "outline"}
                    onClick={() => {
                      setStatusFilter(st);
                      setPage(0);
                    }}
                  >
                    {st}
                  </Button>
                ))}
              </div>
            </div>

            <DataGrid
              columns={recordColumns}
              emptyState={
                <EmptyState
                  description="No payroll records match this filter."
                  icon={AlertTriangle}
                  title="No matching records"
                />
              }
              getRowKey={(r) => r.id}
              rows={recordsQuery.data?.items ?? []}
            />

            {recordsQuery.data && recordsQuery.data.totalPages > 1 ? (
              <Pagination
                onNext={() => setPage((p) => p + 1)}
                onPrevious={() => setPage((p) => Math.max(0, p - 1))}
                page={recordsQuery.data.page + 1}
                totalPages={recordsQuery.data.totalPages}
              />
            ) : null}

            {activeRun.status === "FINALIZED" && (runPayslipsQuery.data?.length ?? 0) > 0 ? (
              <div className="mt-6 rounded-xl border border-border p-4">
                <div className="mb-3 flex items-center justify-between">
                  <div className="font-semibold text-foreground">
                    Generated Payslips ({runPayslipsQuery.data?.length})
                  </div>
                </div>
                <div className="grid gap-2 md:grid-cols-2">
                  {runPayslipsQuery.data!.map((ps) => (
                    <div
                      key={ps.id}
                      className="flex items-center justify-between gap-2 rounded-lg border border-border px-3 py-2 text-xs"
                    >
                      <div>
                        <div className="font-semibold text-foreground">
                          {ps.employeeName} ({ps.employeeCode})
                        </div>
                        <div className="text-muted-foreground">
                          {ps.payslipNumber} • Net {formatCurrency(ps.netPay, ps.currencyCode)}
                        </div>
                      </div>
                      <div className="flex items-center gap-2">
                        <Badge variant={getPayslipStatusVariant(ps.status)}>{ps.status}</Badge>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={async () => {
                            const blob = await payrollApi.downloadAdminPayslipPdf(ps.id);
                            triggerBlobDownload(blob, `${ps.payslipNumber}.pdf`);
                          }}
                        >
                          <Download className="h-3.5 w-3.5" />
                        </Button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ) : null}
          </CardContent>
        </Card>
      ) : null}

      <Dialog
        open={Boolean(detailRecordId)}
        onOpenChange={(open) => {
          if (!open) setDetailRecordId(null);
        }}
      >
        <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>
              {detailQuery.data
                ? `${detailQuery.data.employeeName} (${detailQuery.data.employeeCode})`
                : "Payroll Record Breakdown"}
            </DialogTitle>
            <DialogDescription>
              {detailQuery.data
                ? `${formatPayrollPeriod(detailQuery.data.payrollMonth, detailQuery.data.payrollYear)} • Payable ${detailQuery.data.payableDays} / ${detailQuery.data.totalDaysInBasis} days`
                : "Loading breakdown..."}
            </DialogDescription>
          </DialogHeader>

          {detailQuery.data ? (
            <div className="space-y-4">
              {detailQuery.data.calculationNotes ? (
                <div className="rounded-lg bg-muted/60 p-3 text-xs text-muted-foreground">
                  {detailQuery.data.calculationNotes}
                </div>
              ) : null}

              <div className="space-y-1.5 rounded-xl border border-border p-3 text-sm">
                <div className="text-xs font-semibold uppercase text-muted-foreground">
                  Component Lines
                </div>
                {detailQuery.data.componentLines.map((line) => (
                  <div key={line.id} className="flex justify-between">
                    <span>
                      {line.componentName} ({line.componentType})
                    </span>
                    <span className="font-medium">
                      {formatCurrency(line.calculatedAmount, detailQuery.data!.currencyCode)}
                    </span>
                  </div>
                ))}
              </div>

              {detailQuery.data.adjustments.length > 0 ? (
                <div className="space-y-1.5 rounded-xl border border-border p-3 text-sm">
                  <div className="text-xs font-semibold uppercase text-muted-foreground">
                    Manual Adjustments
                  </div>
                  {detailQuery.data.adjustments.map((adj) => (
                    <div key={adj.id} className="flex justify-between">
                      <span>
                        {adj.adjustmentType}: {adj.label} ({adj.reason})
                      </span>
                      <span className="font-medium">
                        {formatCurrency(adj.amount, detailQuery.data!.currencyCode)}
                      </span>
                    </div>
                  ))}
                </div>
              ) : null}

              <div className="flex justify-between rounded-xl border border-primary/25 bg-primary/5 p-3 font-semibold">
                <span>Net Pay</span>
                <span>{formatCurrency(detailQuery.data.netPay, detailQuery.data.currencyCode)}</span>
              </div>

              {!detailQuery.data.locked &&
              activeRun &&
              (activeRun.status === "DRAFT" || activeRun.status === "CALCULATED") ? (
                <form className="space-y-3 rounded-xl border border-border p-3" onSubmit={handleAddAdjustment}>
                  <div className="text-xs font-semibold uppercase text-muted-foreground">
                    Add Pre-Approval Adjustment
                  </div>
                  <div className="grid grid-cols-3 gap-2">
                    <select
                      className="flex h-9 rounded-lg border border-input bg-background px-2 text-sm"
                      value={adjType}
                      onChange={(e) => setAdjType(e.target.value as "EARNING" | "DEDUCTION")}
                    >
                      <option value="EARNING">Earning (+)</option>
                      <option value="DEDUCTION">Deduction (-)</option>
                    </select>
                    <Input
                      placeholder="Label (e.g. Bonus)"
                      required
                      value={adjLabel}
                      onChange={(e) => setAdjLabel(e.target.value)}
                    />
                    <Input
                      min="0.01"
                      placeholder="Amount"
                      required
                      step="0.01"
                      type="number"
                      value={adjAmount}
                      onChange={(e) => setAdjAmount(e.target.value)}
                    />
                  </div>
                  <div className="flex gap-2">
                    <Input
                      placeholder="Audit reason..."
                      required
                      value={adjReason}
                      onChange={(e) => setAdjReason(e.target.value)}
                    />
                    <Button disabled={addAdjMutation.isPending} size="sm" type="submit">
                      <Plus className="mr-1 h-3.5 w-3.5" />
                      Add
                    </Button>
                  </div>
                </form>
              ) : null}
            </div>
          ) : null}
        </DialogContent>
      </Dialog>

      <Dialog open={policyOpen} onOpenChange={setPolicyOpen}>
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>Payroll Policy Settings</DialogTitle>
            <DialogDescription>Configure proration rules, display name, and payslip release mode.</DialogDescription>
          </DialogHeader>
          <form
            className="space-y-4"
            onSubmit={async (e) => {
              e.preventDefault();
              try {
                await updatePolicyMutation.mutateAsync({
                  ...policyForm,
                  enableLateDeduction: policyQuery.data?.enableLateDeduction ?? false,
                  lateThresholdDays: policyQuery.data?.lateThresholdDays ?? 3,
                  latePenaltyFractionPerUnit: policyQuery.data?.latePenaltyFractionPerUnit ?? 0.5,
                  enableOvertimePay: policyQuery.data?.enableOvertimePay ?? false,
                  overtimeMultiplier: policyQuery.data?.overtimeMultiplier ?? 1.5,
                });
                toast.success("Payroll policy updated.");
                setPolicyOpen(false);
              } catch (err) {
                toast.error(extractApiError(err, "Unable to update policy.").message);
              }
            }}
          >
            <div>
              <Label>Company Name on Payslips</Label>
              <Input
                required
                value={policyForm.companyDisplayName}
                onChange={(e) => setPolicyForm((p) => ({ ...p, companyDisplayName: e.target.value }))}
              />
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label>Currency Code</Label>
                <Input
                  required
                  value={policyForm.currencyCode}
                  onChange={(e) =>
                    setPolicyForm((p) => ({ ...p, currencyCode: e.target.value.toUpperCase() }))
                  }
                />
              </div>
              <div>
                <Label>Proration Basis</Label>
                <select
                  className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                  value={policyForm.prorationBasis}
                  onChange={(e) =>
                    setPolicyForm((p) => ({ ...p, prorationBasis: e.target.value as ProrationBasis }))
                  }
                >
                  <option value="CALENDAR_DAYS">Calendar Days</option>
                  <option value="WORKING_DAYS">Working Days</option>
                </select>
              </div>
            </div>
            <label className="flex items-center gap-2 text-sm">
              <input
                checked={policyForm.autoPublishPayslipsOnFinalize}
                type="checkbox"
                onChange={(e) =>
                  setPolicyForm((p) => ({ ...p, autoPublishPayslipsOnFinalize: e.target.checked }))
                }
              />
              Auto-publish payslips immediately on finalization
            </label>
            <label className="flex items-center gap-2 text-sm">
              <input
                checked={policyForm.treatMissingAttendanceAsAbsent}
                type="checkbox"
                onChange={(e) =>
                  setPolicyForm((p) => ({ ...p, treatMissingAttendanceAsAbsent: e.target.checked }))
                }
              />
              Treat unrecorded working days as absent (off by default)
            </label>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setPolicyOpen(false)}>
                Cancel
              </Button>
              <Button disabled={updatePolicyMutation.isPending} type="submit">
                Save Policy
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
