import { useState } from "react";
import { ShieldCheck } from "lucide-react";
import { useAppSelector } from "@/app/hooks";
import { Badge } from "@/components/ui/badge";
import { PageHeader } from "@/components/ui/page-header";
import { selectCurrentUser } from "@/features/auth/selectors";
import { EmployeeSalariesTab } from "@/features/payroll/components/employee-salaries-tab";
import { PayrollReportsTab } from "@/features/payroll/components/payroll-reports-tab";
import { PayrollRunsWorkspace } from "@/features/payroll/components/payroll-runs-workspace";
import { MyPayslipsPanel } from "@/features/payroll/components/payslip-viewer";
import {
  SalaryComponentsTab,
  SalaryStructuresTab,
} from "@/features/payroll/components/salary-setup-tabs";

type AdminTab = "runs" | "salaries" | "structures" | "components" | "reports" | "my-payslips";

export function PayrollPage() {
  const user = useAppSelector(selectCurrentUser);
  const role = user?.role;
  const isSuperAdmin = role === "SUPER_ADMIN";
  const isPayrollAdmin = role === "SUPER_ADMIN" || role === "HR_ADMIN";

  const [tab, setTab] = useState<AdminTab>(isPayrollAdmin ? "runs" : "my-payslips");

  const tabs: Array<{ key: AdminTab; label: string }> = isPayrollAdmin
    ? [
        { key: "runs", label: "Payroll Runs" },
        { key: "salaries", label: "Employee Salaries" },
        { key: "structures", label: "Salary Structures" },
        { key: "components", label: "Components" },
        { key: "reports", label: "Reports & Export" },
        { key: "my-payslips", label: "My Payslips" },
      ]
    : [{ key: "my-payslips", label: "My Payslips" }];

  return (
    <div className="space-y-6">
      <PageHeader
        actions={
          <Badge variant="outline" className="gap-1.5">
            <ShieldCheck className="h-3.5 w-3.5 text-primary" />
            {isSuperAdmin
              ? "Super Admin Approval & Finalization Authority"
              : isPayrollAdmin
                ? "HR Payroll Preparation Access"
                : "Employee Payslip Self-Service"}
          </Badge>
        }
        description={
          isPayrollAdmin
            ? "Manage salary components, structures, effective-dated compensation, monthly payroll runs, approvals, and payslips."
            : "Inspect and download your published monthly payslips."
        }
        eyebrow="Compensation"
        title="Payroll Management"
      />

      {tabs.length > 1 ? (
        <div className="flex flex-wrap gap-2 border-b border-border pb-3">
          {tabs.map((item) => (
            <button
              key={item.key}
              type="button"
              onClick={() => setTab(item.key)}
              className={`rounded-lg px-3.5 py-2 text-sm font-medium transition ${
                tab === item.key
                  ? "bg-primary text-primary-foreground shadow-sm"
                  : "bg-card text-muted-foreground hover:bg-accent hover:text-foreground"
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
      ) : null}

      {isPayrollAdmin && tab === "runs" ? (
        <PayrollRunsWorkspace isSuperAdmin={isSuperAdmin} />
      ) : null}
      {isPayrollAdmin && tab === "salaries" ? <EmployeeSalariesTab /> : null}
      {isPayrollAdmin && tab === "structures" ? <SalaryStructuresTab /> : null}
      {isPayrollAdmin && tab === "components" ? <SalaryComponentsTab /> : null}
      {isPayrollAdmin && tab === "reports" ? <PayrollReportsTab /> : null}
      {tab === "my-payslips" ? <MyPayslipsPanel /> : null}
    </div>
  );
}
