import { useState } from "react";
import { History, Plus, Wallet } from "lucide-react";
import { useQuery } from "@tanstack/react-query";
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
import { extractApiError } from "@/features/departments/lib/api-error";
import { employeesApi } from "@/features/employees/api/employees-api";
import {
  useAssignEmployeeSalaryMutation,
  useEmployeeCompensationQuery,
  useEmployeeSalariesQuery,
  useSalaryStructuresQuery,
} from "@/features/payroll/hooks/use-payroll";
import { formatCurrency } from "@/features/payroll/lib/payroll-format";
import type { EmployeeSalaryItem } from "@/types/payroll";

export function EmployeeSalariesTab() {
  const [activeOnly, setActiveOnly] = useState(true);
  const [selectedEmpId, setSelectedEmpId] = useState<string | null>(null);
  const [assignModalOpen, setAssignModalOpen] = useState(false);

  const [formEmployeeId, setFormEmployeeId] = useState("");
  const [structureId, setStructureId] = useState("");
  const [monthlyGross, setMonthlyGross] = useState("65000");
  const [effectiveFrom, setEffectiveFrom] = useState(() => new Date().toISOString().slice(0, 10));
  const [revisionReason, setRevisionReason] = useState("");

  const salariesQuery = useEmployeeSalariesQuery(activeOnly, true);
  const structuresQuery = useSalaryStructuresQuery(true);
  const employeesQuery = useQuery({
    queryKey: ["payroll", "employee-directory"],
    queryFn: () => employeesApi.list({ page: 0, size: 100, sortBy: "employeeCode", sortDir: "asc" }),
  });
  const detailQuery = useEmployeeCompensationQuery(selectedEmpId);
  const assignMutation = useAssignEmployeeSalaryMutation();

  function openAssignDialog(employeeId?: string, currentGross?: number, currentStructureId?: string) {
    const fallbackEmp = employeesQuery.data?.items?.[0]?.id ?? "";
    const fallbackStruct = structuresQuery.data?.[0]?.id ?? "";
    setFormEmployeeId(employeeId || fallbackEmp);
    setStructureId(currentStructureId || fallbackStruct);
    setMonthlyGross(currentGross ? String(currentGross) : "65000");
    setEffectiveFrom(new Date().toISOString().slice(0, 10));
    setRevisionReason("");
    setAssignModalOpen(true);
  }

  async function handleAssign(e: React.FormEvent) {
    e.preventDefault();
    if (!formEmployeeId || !structureId) {
      toast.error("Select both an employee and a salary structure.");
      return;
    }
    try {
      await assignMutation.mutateAsync({
        employeeId: formEmployeeId,
        payload: {
          salaryStructureId: structureId,
          monthlyGross: Number(monthlyGross),
          effectiveFrom,
          revisionReason: revisionReason || undefined,
        },
      });
      toast.success("Employee compensation saved.");
      setAssignModalOpen(false);
    } catch (err) {
      toast.error(extractApiError(err, "Unable to save employee salary.").message);
    }
  }

  const columns: DataGridColumn<EmployeeSalaryItem>[] = [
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
      key: "structure",
      header: "Structure",
      render: (r) => (
        <div>
          <div className="font-medium text-foreground">{r.salaryStructureName}</div>
          <div className="text-xs text-muted-foreground">{r.salaryStructureCode}</div>
        </div>
      ),
    },
    {
      key: "gross",
      header: "Monthly Gross",
      render: (r) => (
        <span className="font-semibold text-foreground">
          {formatCurrency(r.monthlyGross, r.currencyCode)}
        </span>
      ),
    },
    {
      key: "effective",
      header: "Effective Window",
      render: (r) => (
        <span className="text-sm text-muted-foreground">
          {r.effectiveFrom} {r.effectiveTo ? `to ${r.effectiveTo}` : "onward"}
        </span>
      ),
    },
    {
      key: "status",
      header: "Status",
      render: (r) => (
        <Badge variant={r.activeCurrently ? "success" : "outline"}>
          {r.activeCurrently ? "CURRENT" : "HISTORICAL"}
        </Badge>
      ),
    },
    {
      key: "actions",
      header: "Actions",
      render: (r) => (
        <div className="flex flex-wrap gap-2">
          <Button size="sm" variant="outline" onClick={() => setSelectedEmpId(r.employeeId)}>
            <History className="mr-1.5 h-3.5 w-3.5" />
            History
          </Button>
          <Button
            size="sm"
            variant="secondary"
            onClick={() => openAssignDialog(r.employeeId, r.monthlyGross, r.salaryStructureId)}
          >
            Revise
          </Button>
        </div>
      ),
    },
  ];

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <CardTitle>Employee Compensation & Revisions</CardTitle>
              <CardDescription>
                Assign base monthly gross, structure templates, and effective-dated salary revisions.
              </CardDescription>
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <Button
                size="sm"
                variant={activeOnly ? "primary" : "outline"}
                onClick={() => setActiveOnly(true)}
              >
                Current Active
              </Button>
              <Button
                size="sm"
                variant={!activeOnly ? "primary" : "outline"}
                onClick={() => setActiveOnly(false)}
              >
                All Revisions
              </Button>
              <Button onClick={() => openAssignDialog()}>
                <Plus className="mr-1.5 h-4 w-4" />
                Assign / Revise Salary
              </Button>
            </div>
          </div>
        </CardHeader>
        <CardContent>
          <DataGrid
            columns={columns}
            emptyState={
              <EmptyState
                description="Assign salary structures to active employees to include them in monthly payroll runs."
                icon={Wallet}
                title="No salary records found"
              />
            }
            getRowKey={(r) => r.id}
            rows={salariesQuery.data ?? []}
          />
        </CardContent>
      </Card>

      <Dialog
        open={Boolean(selectedEmpId)}
        onOpenChange={(open) => {
          if (!open) setSelectedEmpId(null);
        }}
      >
        <DialogContent className="max-h-[85vh] max-w-2xl overflow-y-auto">
          <DialogHeader>
            <DialogTitle>
              {detailQuery.data
                ? `${detailQuery.data.employeeName} (${detailQuery.data.employeeCode})`
                : "Compensation History"}
            </DialogTitle>
            <DialogDescription>
              {detailQuery.data
                ? `${detailQuery.data.departmentName} • ${detailQuery.data.designation}`
                : "Loading revision timeline..."}
            </DialogDescription>
          </DialogHeader>
          {detailQuery.data ? (
            <div className="space-y-3">
              {detailQuery.data.revisionHistory.map((rev) => (
                <div
                  key={rev.id}
                  className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-border p-3"
                >
                  <div>
                    <div className="font-semibold text-foreground">
                      {formatCurrency(rev.monthlyGross, rev.currencyCode)} — {rev.salaryStructureName}
                    </div>
                    <div className="text-xs text-muted-foreground">
                      Effective {rev.effectiveFrom} {rev.effectiveTo ? `to ${rev.effectiveTo}` : "onward"}
                      {rev.revisionReason ? ` • ${rev.revisionReason}` : ""}
                    </div>
                  </div>
                  <Badge variant={rev.activeCurrently ? "success" : "outline"}>
                    {rev.activeCurrently ? "ACTIVE" : "CLOSED"}
                  </Badge>
                </div>
              ))}
            </div>
          ) : null}
        </DialogContent>
      </Dialog>

      <Dialog open={assignModalOpen} onOpenChange={setAssignModalOpen}>
        <DialogContent className="max-w-lg">
          <DialogHeader>
            <DialogTitle>Assign or Revise Employee Salary</DialogTitle>
            <DialogDescription>
              Revisions effective after an active open-ended salary automatically close the prior period on the previous day.
            </DialogDescription>
          </DialogHeader>
          <form className="space-y-4" onSubmit={handleAssign}>
            <div>
              <Label htmlFor="sal-emp">Employee</Label>
              <select
                id="sal-emp"
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                required
                value={formEmployeeId}
                onChange={(e) => setFormEmployeeId(e.target.value)}
              >
                <option value="">Select employee...</option>
                {(employeesQuery.data?.items ?? []).map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.employeeCode} — {emp.firstName} {emp.lastName} ({emp.employmentStatus})
                  </option>
                ))}
              </select>
            </div>
            <div>
              <Label htmlFor="sal-struct">Salary Structure</Label>
              <select
                id="sal-struct"
                className="mt-1 flex h-10 w-full rounded-lg border border-input bg-background px-3 text-sm"
                required
                value={structureId}
                onChange={(e) => setStructureId(e.target.value)}
              >
                <option value="">Select structure...</option>
                {(structuresQuery.data ?? []).map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name} ({s.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="grid grid-cols-2 gap-3">
              <div>
                <Label htmlFor="sal-gross">Monthly Gross</Label>
                <Input
                  id="sal-gross"
                  min="1"
                  required
                  step="0.01"
                  type="number"
                  value={monthlyGross}
                  onChange={(e) => setMonthlyGross(e.target.value)}
                />
              </div>
              <div>
                <Label htmlFor="sal-from">Effective From</Label>
                <Input
                  id="sal-from"
                  required
                  type="date"
                  value={effectiveFrom}
                  onChange={(e) => setEffectiveFrom(e.target.value)}
                />
              </div>
            </div>
            <div>
              <Label htmlFor="sal-reason">Revision Reason</Label>
              <Input
                id="sal-reason"
                placeholder="e.g. Annual increment / Onboarding package"
                value={revisionReason}
                onChange={(e) => setRevisionReason(e.target.value)}
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button type="button" variant="outline" onClick={() => setAssignModalOpen(false)}>
                Cancel
              </Button>
              <Button disabled={assignMutation.isPending} type="submit">
                {assignMutation.isPending ? "Saving..." : "Save Salary"}
              </Button>
            </div>
          </form>
        </DialogContent>
      </Dialog>
    </div>
  );
}
