import { useState } from "react";
import { Download, Eye, FileText, ShieldCheck } from "lucide-react";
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
import { ErrorState } from "@/components/ui/error-state";
import { Pagination } from "@/components/ui/pagination";
import { Skeleton } from "@/components/ui/skeleton";
import { extractApiError } from "@/features/departments/lib/api-error";
import { payrollApi } from "@/features/payroll/api/payroll-api";
import { useMyPayslipDetailQuery, useMyPayslipsQuery } from "@/features/payroll/hooks/use-payroll";
import {
  formatCurrency,
  formatPayrollPeriod,
  getPayslipStatusVariant,
  triggerBlobDownload,
} from "@/features/payroll/lib/payroll-format";
import { formatDate } from "@/lib/utils";
import type { PayslipItem } from "@/types/payroll";

export function MyPayslipsPanel() {
  const [page, setPage] = useState(0);
  const [selectedPayslipId, setSelectedPayslipId] = useState<string | null>(null);
  const [downloadingId, setDownloadingId] = useState<string | null>(null);

  const listQuery = useMyPayslipsQuery(page, 10, true);
  const detailQuery = useMyPayslipDetailQuery(selectedPayslipId);

  async function handleDownloadPdf(item: PayslipItem) {
    setDownloadingId(item.id);
    try {
      const blob = await payrollApi.downloadMyPayslipPdf(item.id);
      triggerBlobDownload(blob, `${item.payslipNumber}.pdf`);
      toast.success(`Downloaded ${item.payslipNumber}.pdf`);
    } catch (err) {
      toast.error(extractApiError(err, "Failed to download payslip PDF.").message);
    } finally {
      setDownloadingId(null);
    }
  }

  const columns: DataGridColumn<PayslipItem>[] = [
    {
      key: "period",
      header: "Pay Period",
      render: (row) => (
        <div>
          <div className="font-semibold text-foreground">
            {formatPayrollPeriod(row.payrollMonth, row.payrollYear)}
          </div>
          <div className="text-xs text-muted-foreground">{row.payslipNumber}</div>
        </div>
      ),
    },
    {
      key: "gross",
      header: "Gross Earnings",
      render: (row) => (
        <span className="font-medium text-foreground">
          {formatCurrency(row.grossEarnings, row.currencyCode)}
        </span>
      ),
    },
    {
      key: "deductions",
      header: "Total Deductions",
      render: (row) => (
        <span className="text-muted-foreground">
          {formatCurrency(row.totalDeductions, row.currencyCode)}
        </span>
      ),
    },
    {
      key: "net",
      header: "Net Pay",
      render: (row) => (
        <span className="font-semibold text-foreground">
          {formatCurrency(row.netPay, row.currencyCode)}
        </span>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (row) => (
        <Badge variant={getPayslipStatusVariant(row.status)}>{row.status}</Badge>
      ),
    },
    {
      key: "publishedAt",
      header: "Published",
      render: (row) => (
        <span className="text-sm text-muted-foreground">
          {row.publishedAt ? formatDate(row.publishedAt) : "—"}
        </span>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (row) => (
        <div className="flex items-center gap-2">
          <Button
            size="sm"
            variant="outline"
            onClick={() => setSelectedPayslipId(row.id)}
          >
            <Eye className="mr-1.5 h-3.5 w-3.5" />
            View
          </Button>
          <Button
            size="sm"
            variant="primary"
            disabled={downloadingId === row.id}
            onClick={() => handleDownloadPdf(row)}
          >
            <Download className="mr-1.5 h-3.5 w-3.5" />
            {downloadingId === row.id ? "Downloading..." : "PDF"}
          </Button>
        </div>
      ),
    },
  ];

  const data = listQuery.data;

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Published Payslips</CardTitle>
              <CardDescription>
                View itemized earnings, attendance/LOP breakdown, and download official PDF payslips.
              </CardDescription>
            </div>
            <Badge variant="outline" className="gap-1.5">
              <ShieldCheck className="h-3.5 w-3.5 text-primary" />
              Private Employee Access
            </Badge>
          </div>
        </CardHeader>
        <CardContent>
          {listQuery.isLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-12 w-full" />
              <Skeleton className="h-12 w-full" />
            </div>
          ) : listQuery.isError ? (
            <ErrorState
              description={extractApiError(listQuery.error, "Unable to load your payslips.").message}
              onRetry={() => listQuery.refetch()}
              title="Payslips unavailable"
            />
          ) : (
            <>
              <DataGrid
                columns={columns}
                emptyState={
                  <EmptyState
                    description="Your published payslips will appear here once payroll for a pay period is finalized and released."
                    icon={FileText}
                    title="No published payslips yet"
                  />
                }
                getRowKey={(row) => row.id}
                rows={data?.items ?? []}
              />
              {data && data.totalPages > 1 ? (
                <div className="mt-4">
                  <Pagination
                    onNext={() => setPage((p) => p + 1)}
                    onPrevious={() => setPage((p) => Math.max(0, p - 1))}
                    page={data.page + 1}
                    totalPages={data.totalPages}
                  />
                </div>
              ) : null}
            </>
          )}
        </CardContent>
      </Card>

      <Dialog
        open={Boolean(selectedPayslipId)}
        onOpenChange={(open) => {
          if (!open) setSelectedPayslipId(null);
        }}
      >
        <DialogContent className="max-h-[90vh] max-w-3xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>
              {detailQuery.data
                ? `Payslip — ${formatPayrollPeriod(detailQuery.data.payrollMonth, detailQuery.data.payrollYear)}`
                : "Payslip Details"}
            </DialogTitle>
            <DialogDescription>
              {detailQuery.data?.payslipNumber ?? "Loading payslip statement..."}
            </DialogDescription>
          </DialogHeader>

          {detailQuery.isLoading ? (
            <div className="space-y-3 py-4">
              <Skeleton className="h-20 w-full" />
              <Skeleton className="h-40 w-full" />
            </div>
          ) : detailQuery.isError ? (
            <ErrorState
              description={extractApiError(detailQuery.error, "Could not load payslip detail.").message}
              onRetry={() => detailQuery.refetch()}
              title="Failed to load payslip"
            />
          ) : detailQuery.data ? (
            <div className="space-y-5">
              <div className="rounded-xl border border-border bg-muted/40 p-4">
                <div className="flex flex-wrap items-start justify-between gap-4">
                  <div>
                    <div className="text-sm font-semibold text-foreground">
                      {detailQuery.data.companyDisplayName}
                    </div>
                    <div className="mt-1 text-lg font-bold text-foreground">
                      {detailQuery.data.employeeName} ({detailQuery.data.employeeCode})
                    </div>
                    <div className="text-xs text-muted-foreground">
                      {detailQuery.data.departmentName} • {detailQuery.data.designation} • Structure:{" "}
                      {detailQuery.data.salaryStructureName}
                    </div>
                  </div>
                  <Button
                    size="sm"
                    onClick={async () => {
                      const d = detailQuery.data!;
                      const blob = await payrollApi.downloadMyPayslipPdf(d.id);
                      triggerBlobDownload(blob, `${d.payslipNumber}.pdf`);
                    }}
                  >
                    <Download className="mr-1.5 h-3.5 w-3.5" />
                    Download PDF
                  </Button>
                </div>

                <div className="mt-4 grid grid-cols-2 gap-2 border-t border-border pt-3 text-xs sm:grid-cols-4">
                  <div>
                    <span className="text-muted-foreground">Payable / Basis:</span>{" "}
                    <span className="font-semibold">
                      {detailQuery.data.payableDays} / {detailQuery.data.totalDaysInBasis} days
                    </span>
                  </div>
                  <div>
                    <span className="text-muted-foreground">Paid Leave:</span>{" "}
                    <span className="font-semibold">{detailQuery.data.paidLeaveDays} d</span>
                  </div>
                  <div>
                    <span className="text-muted-foreground">Unpaid Leave:</span>{" "}
                    <span className="font-semibold">{detailQuery.data.unpaidLeaveDays} d</span>
                  </div>
                  <div>
                    <span className="text-muted-foreground">LOP Days:</span>{" "}
                    <span className="font-semibold">{detailQuery.data.lopDays} d</span>
                  </div>
                </div>
              </div>

              <div className="grid gap-4 md:grid-cols-2">
                <div className="rounded-xl border border-border p-4">
                  <div className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                    Earnings
                  </div>
                  <div className="space-y-2 text-sm">
                    {detailQuery.data.earnings.map((line) => (
                      <div key={line.componentCode} className="flex justify-between gap-2">
                        <span className="text-foreground">
                          {line.componentName}
                          {line.prorated ? (
                            <span className="ml-1 text-xs text-muted-foreground">(Prorated)</span>
                          ) : null}
                        </span>
                        <span className="font-medium">
                          {formatCurrency(line.calculatedAmount, detailQuery.data!.currencyCode)}
                        </span>
                      </div>
                    ))}
                    {detailQuery.data.adjustments
                      .filter((a) => a.adjustmentType === "EARNING")
                      .map((a, idx) => (
                        <div key={idx} className="flex justify-between gap-2 text-success">
                          <span>Adjustment: {a.label}</span>
                          <span className="font-medium">
                            {formatCurrency(a.amount, detailQuery.data!.currencyCode)}
                          </span>
                        </div>
                      ))}
                  </div>
                  <div className="mt-3 flex justify-between border-t border-border pt-2 text-sm font-semibold">
                    <span>Gross Earnings</span>
                    <span>
                      {formatCurrency(detailQuery.data.grossEarnings, detailQuery.data.currencyCode)}
                    </span>
                  </div>
                </div>

                <div className="rounded-xl border border-border p-4">
                  <div className="mb-3 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                    Deductions
                  </div>
                  <div className="space-y-2 text-sm">
                    {detailQuery.data.deductions.map((line) => (
                      <div key={line.componentCode} className="flex justify-between gap-2">
                        <span className="text-foreground">{line.componentName}</span>
                        <span className="font-medium">
                          {formatCurrency(line.calculatedAmount, detailQuery.data!.currencyCode)}
                        </span>
                      </div>
                    ))}
                    {detailQuery.data.adjustments
                      .filter((a) => a.adjustmentType === "DEDUCTION")
                      .map((a, idx) => (
                        <div key={idx} className="flex justify-between gap-2 text-danger">
                          <span>Adjustment: {a.label}</span>
                          <span className="font-medium">
                            {formatCurrency(a.amount, detailQuery.data!.currencyCode)}
                          </span>
                        </div>
                      ))}
                  </div>
                  <div className="mt-3 flex justify-between border-t border-border pt-2 text-sm font-semibold">
                    <span>Total Deductions</span>
                    <span>
                      {formatCurrency(detailQuery.data.totalDeductions, detailQuery.data.currencyCode)}
                    </span>
                  </div>
                </div>
              </div>

              <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-primary/30 bg-primary/5 p-4">
                <div>
                  <div className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                    Net Pay Credited
                  </div>
                  <div className="text-2xl font-bold text-primary">
                    {formatCurrency(detailQuery.data.netPay, detailQuery.data.currencyCode)}
                  </div>
                </div>
                {detailQuery.data.employerContributions > 0 ? (
                  <div className="text-right text-xs text-muted-foreground">
                    <div>Employer Contributions (non-deductible):</div>
                    <div className="font-semibold text-foreground">
                      {formatCurrency(detailQuery.data.employerContributions, detailQuery.data.currencyCode)}
                    </div>
                  </div>
                ) : null}
              </div>

              <div className="text-xs text-muted-foreground">
                {detailQuery.data.statutoryDisclaimer}
              </div>
            </div>
          ) : null}
        </DialogContent>
      </Dialog>
    </div>
  );
}
