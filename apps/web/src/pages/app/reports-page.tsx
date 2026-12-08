import { useEffect, useState } from "react";
import { Download, FileSpreadsheet, FileText, ShieldCheck } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent } from "@/components/ui/card";
import { ErrorState } from "@/components/ui/error-state";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Loader } from "@/components/ui/loader";
import { PageHeader } from "@/components/ui/page-header";
import { extractApiError } from "@/features/departments/lib/api-error";
import {
  AttendanceReportTab,
  DepartmentReportTab,
  ExecutiveOverviewTab,
  WorkforceReportTab,
} from "@/features/reports/components/overview-and-people-tabs";
import {
  DocumentsReportTab,
  HelpdeskReportTab,
  LeaveReportTab,
  PayrollReportTab,
  RecruitmentReportTab,
} from "@/features/reports/components/ops-report-tabs";
import { executiveReportsApi } from "@/features/reports/api/reports-api";
import { useReportAccessQuery } from "@/features/reports/hooks/use-reports";
import type { ExecutiveReportType, ReportFilterParams, ReportGranularity } from "@/types/reports";

const TAB_LABELS: Record<ExecutiveReportType, string> = {
  OVERVIEW: "Executive Overview",
  WORKFORCE: "Workforce",
  DEPARTMENTS: "Departments",
  ATTENDANCE: "Attendance",
  LEAVE: "Leave",
  PAYROLL: "Payroll",
  RECRUITMENT: "Recruitment",
  DOCUMENTS: "Documents",
  HELPDESK: "Helpdesk",
};

function isoDate(d: Date) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function ReportsPage() {
  const accessQuery = useReportAccessQuery();
  const access = accessQuery.data;

  const [tab, setTab] = useState<ExecutiveReportType>("OVERVIEW");
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [granularity, setGranularity] = useState<ReportGranularity>("MONTHLY");
  const [departmentId, setDepartmentId] = useState("");
  const [employeeId, setEmployeeId] = useState("");
  const [exporting, setExporting] = useState<"csv" | "pdf" | null>(null);

  useEffect(() => {
    if (access && !startDate && !endDate) {
      setStartDate(access.defaultStartDate);
      setEndDate(access.defaultEndDate);
    }
  }, [access, startDate, endDate]);

  if (accessQuery.isLoading) {
    return <Loader />;
  }

  if (accessQuery.isError || !access) {
    return (
      <ErrorState
        title="Unable to initialize Executive Reports"
        description={extractApiError(accessQuery.error, "Failed to verify reporting permissions.").message}
      />
    );
  }

  const allowedReports = access.allowedReports;
  const activeTab: ExecutiveReportType = allowedReports.includes(tab) ? tab : "OVERVIEW";

  const filters: ReportFilterParams = {
    startDate: startDate || undefined,
    endDate: endDate || undefined,
    granularity,
    departmentId: departmentId || undefined,
    employeeId: employeeId || undefined,
  };

  const applyPreset = (preset: "30D" | "QTD" | "YTD" | "12M") => {
    const now = new Date();
    const end = isoDate(now);
    let start: Date;
    if (preset === "30D") {
      start = new Date(now.getTime() - 29 * 86_400_000);
    } else if (preset === "QTD") {
      const qMonth = Math.floor(now.getMonth() / 3) * 3;
      start = new Date(now.getFullYear(), qMonth, 1);
    } else if (preset === "YTD") {
      start = new Date(now.getFullYear(), 0, 1);
    } else {
      start = new Date(now.getFullYear(), now.getMonth() - 11, 1);
    }
    setStartDate(isoDate(start));
    setEndDate(end);
  };

  const handleExport = async (format: "csv" | "pdf") => {
    try {
      setExporting(format);
      const blob = await executiveReportsApi.exportReport(format, activeTab, filters);
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `hrms-${activeTab.toLowerCase()}-report.${format}`;
      a.click();
      URL.revokeObjectURL(url);
      toast.success(`Exported ${TAB_LABELS[activeTab]} as ${format.toUpperCase()}`);
    } catch (err) {
      toast.error(extractApiError(err, `Failed to export ${format.toUpperCase()} report`).message);
    } finally {
      setExporting(null);
    }
  };

  const filteredEmployees = access.employees.filter(
    (e) => !departmentId || e.departmentId === departmentId,
  );

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow="Analytics & Insights"
        title="Executive Reports & Analytics"
        description="Real-time cross-module workforce, operational, financial, compliance, and SLA reporting strictly scoped to your authorization."
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <Badge variant="outline" className="gap-1.5 px-2.5 py-1 text-xs">
              <ShieldCheck className="h-3.5 w-3.5 text-primary" />
              {access.scopeLabel}
            </Badge>
            <Button
              size="sm"
              variant="outline"
              onClick={() => handleExport("csv")}
              disabled={exporting !== null}
              className="gap-1.5"
            >
              <FileSpreadsheet className="h-3.5 w-3.5" />
              {exporting === "csv" ? "Exporting..." : "Export CSV"}
            </Button>
            <Button
              size="sm"
              onClick={() => handleExport("pdf")}
              disabled={exporting !== null}
              className="gap-1.5"
            >
              <FileText className="h-3.5 w-3.5" />
              {exporting === "pdf" ? "Generating PDF..." : "Export PDF"}
            </Button>
          </div>
        }
      />

      {/* Global Filters */}
      <Card>
        <CardContent className="space-y-3 pt-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex flex-wrap gap-1.5">
              <Button size="sm" variant="outline" onClick={() => applyPreset("30D")}>
                Last 30 Days
              </Button>
              <Button size="sm" variant="outline" onClick={() => applyPreset("QTD")}>
                Quarter to Date
              </Button>
              <Button size="sm" variant="outline" onClick={() => applyPreset("YTD")}>
                Year to Date
              </Button>
              <Button size="sm" variant="outline" onClick={() => applyPreset("12M")}>
                Last 12 Months
              </Button>
            </div>
            <span className="inline-flex items-center gap-1 text-[11px] text-muted-foreground">
              <Download className="h-3 w-3" /> Exports honor active scope & filters
            </span>
          </div>

          <div className="grid gap-3 sm:grid-cols-2 md:grid-cols-5">
            <div className="space-y-1">
              <Label className="text-xs">Start Date</Label>
              <Input
                type="date"
                className="h-9 text-xs"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
              />
            </div>

            <div className="space-y-1">
              <Label className="text-xs">End Date</Label>
              <Input
                type="date"
                className="h-9 text-xs"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
              />
            </div>

            <div className="space-y-1">
              <Label className="text-xs">Grouping</Label>
              <select
                className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                value={granularity}
                onChange={(e) => setGranularity(e.target.value as ReportGranularity)}
              >
                <option value="MONTHLY">Monthly Trend</option>
                <option value="YEARLY">Yearly Summary</option>
              </select>
            </div>

            {access.canFilterDepartment && (
              <div className="space-y-1">
                <Label className="text-xs">Department</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                  value={departmentId}
                  onChange={(e) => {
                    setDepartmentId(e.target.value);
                    setEmployeeId("");
                  }}
                >
                  <option value="">All Authorized Departments</option>
                  {access.departments.map((d) => (
                    <option key={d.id} value={d.id}>
                      {d.name} ({d.code})
                    </option>
                  ))}
                </select>
              </div>
            )}

            {access.canFilterEmployee && (
              <div className="space-y-1">
                <Label className="text-xs">Employee Filter</Label>
                <select
                  className="h-9 w-full rounded-md border bg-background px-2 text-xs"
                  value={employeeId}
                  onChange={(e) => setEmployeeId(e.target.value)}
                >
                  <option value="">All Authorized Employees</option>
                  {filteredEmployees.map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.fullName} ({emp.employeeCode})
                    </option>
                  ))}
                </select>
              </div>
            )}
          </div>
        </CardContent>
      </Card>

      {/* Role-Gated Tab Strip */}
      <div className="flex flex-wrap gap-1.5 border-b pb-3">
        {allowedReports.map((key) => (
          <button
            key={key}
            type="button"
            onClick={() => setTab(key)}
            className={`rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
              activeTab === key
                ? "bg-primary text-primary-foreground"
                : "text-muted-foreground hover:bg-accent hover:text-foreground"
            }`}
          >
            {TAB_LABELS[key]}
          </button>
        ))}
      </div>

      {activeTab === "OVERVIEW" && (
        <ExecutiveOverviewTab
          filters={filters}
          allowedReports={allowedReports}
          onSelectTab={setTab}
        />
      )}
      {activeTab === "WORKFORCE" && <WorkforceReportTab filters={filters} />}
      {activeTab === "DEPARTMENTS" && <DepartmentReportTab filters={filters} />}
      {activeTab === "ATTENDANCE" && <AttendanceReportTab filters={filters} />}
      {activeTab === "LEAVE" && <LeaveReportTab filters={filters} />}
      {activeTab === "PAYROLL" && <PayrollReportTab filters={filters} />}
      {activeTab === "RECRUITMENT" && <RecruitmentReportTab filters={filters} />}
      {activeTab === "DOCUMENTS" && <DocumentsReportTab filters={filters} />}
      {activeTab === "HELPDESK" && <HelpdeskReportTab filters={filters} />}
    </div>
  );
}
