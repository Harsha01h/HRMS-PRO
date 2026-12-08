import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { payrollApi } from "@/features/payroll/api/payroll-api";
import type {
  AssignEmployeeSalaryPayload,
  PayrollRecordStatus,
  SalaryComponentPayload,
  SalaryStructurePayload,
  UpdatePayrollPolicyPayload,
} from "@/types/payroll";

export const payrollKeys = {
  all: ["payroll"] as const,
  policy: () => [...payrollKeys.all, "policy"] as const,
  components: () => [...payrollKeys.all, "components"] as const,
  structures: () => [...payrollKeys.all, "structures"] as const,
  employeeSalaries: (activeOnly: boolean) => [...payrollKeys.all, "employee-salaries", activeOnly] as const,
  employeeDetail: (employeeId: string) => [...payrollKeys.all, "employee-detail", employeeId] as const,
  runs: () => [...payrollKeys.all, "runs"] as const,
  runRecords: (runId: string, params: Record<string, unknown>) =>
    [...payrollKeys.all, "run-records", runId, params] as const,
  recordDetail: (recordId: string) => [...payrollKeys.all, "record-detail", recordId] as const,
  runPayslips: (runId: string) => [...payrollKeys.all, "run-payslips", runId] as const,
  myPayslips: (page: number, size: number) => [...payrollKeys.all, "my-payslips", page, size] as const,
  myPayslipDetail: (payslipId: string) => [...payrollKeys.all, "my-payslip", payslipId] as const,
  summaryReport: (runId: string) => [...payrollKeys.all, "report-summary", runId] as const,
  departmentReport: (runId: string) => [...payrollKeys.all, "report-dept", runId] as const,
  monthlyReport: () => [...payrollKeys.all, "report-monthly"] as const,
};

export function usePayrollPolicyQuery(enabled = true) {
  return useQuery({
    queryKey: payrollKeys.policy(),
    queryFn: () => payrollApi.getPolicy(),
    enabled,
  });
}

export function useUpdatePayrollPolicyMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: UpdatePayrollPolicyPayload) => payrollApi.updatePolicy(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: payrollKeys.policy() });
    },
  });
}

export function useSalaryComponentsQuery(enabled = true) {
  return useQuery({
    queryKey: payrollKeys.components(),
    queryFn: () => payrollApi.listComponents(),
    enabled,
  });
}

export function useSaveSalaryComponentMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id?: string; payload: SalaryComponentPayload }) =>
      id ? payrollApi.updateComponent(id, payload) : payrollApi.createComponent(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: payrollKeys.components() });
      qc.invalidateQueries({ queryKey: payrollKeys.structures() });
    },
  });
}

export function useSalaryStructuresQuery(enabled = true) {
  return useQuery({
    queryKey: payrollKeys.structures(),
    queryFn: () => payrollApi.listStructures(),
    enabled,
  });
}

export function useSaveSalaryStructureMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id?: string; payload: SalaryStructurePayload }) =>
      id ? payrollApi.updateStructure(id, payload) : payrollApi.createStructure(payload),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: payrollKeys.structures() });
    },
  });
}

export function usePreviewStructureMutation() {
  return useMutation({
    mutationFn: ({ id, monthlyGross }: { id: string; monthlyGross: number }) =>
      payrollApi.previewStructure(id, monthlyGross),
  });
}

export function useEmployeeSalariesQuery(activeOnly = true, enabled = true) {
  return useQuery({
    queryKey: payrollKeys.employeeSalaries(activeOnly),
    queryFn: () => payrollApi.listEmployeeSalaries(activeOnly),
    enabled,
  });
}

export function useEmployeeCompensationQuery(employeeId: string | null) {
  return useQuery({
    queryKey: payrollKeys.employeeDetail(employeeId ?? ""),
    queryFn: () => payrollApi.getEmployeeCompensation(employeeId!),
    enabled: Boolean(employeeId),
  });
}

export function useAssignEmployeeSalaryMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      employeeId,
      payload,
    }: {
      employeeId: string;
      payload: AssignEmployeeSalaryPayload;
    }) => payrollApi.assignEmployeeSalary(employeeId, payload),
    onSuccess: (_data, vars) => {
      qc.invalidateQueries({ queryKey: payrollKeys.employeeSalaries(true) });
      qc.invalidateQueries({ queryKey: payrollKeys.employeeSalaries(false) });
      qc.invalidateQueries({ queryKey: payrollKeys.employeeDetail(vars.employeeId) });
    },
  });
}

export function usePayrollRunsQuery(enabled = true) {
  return useQuery({
    queryKey: payrollKeys.runs(),
    queryFn: () => payrollApi.listRuns(),
    enabled,
  });
}

export function useInitiatePayrollRunMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ month, year, notes }: { month: number; year: number; notes?: string }) =>
      payrollApi.initiateRun(month, year, notes),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: payrollKeys.all });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
      qc.invalidateQueries({ queryKey: ["notifications"] });
    },
  });
}

export function usePayrollRunActionMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      runId,
      action,
      notes,
    }: {
      runId: string;
      action: "recalculate" | "approve" | "finalize" | "publish" | "cancel";
      notes?: string;
    }) => {
      switch (action) {
        case "recalculate":
          return payrollApi.recalculateRun(runId);
        case "approve":
          return payrollApi.approveRun(runId, notes);
        case "finalize":
          return payrollApi.finalizeRun(runId, notes);
        case "publish":
          return payrollApi.publishRunPayslips(runId);
        case "cancel":
          return payrollApi.cancelRun(runId, notes);
      }
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: payrollKeys.all });
      qc.invalidateQueries({ queryKey: ["dashboard"] });
      qc.invalidateQueries({ queryKey: ["notifications"] });
    },
  });
}

export function useRunRecordsQuery(
  runId: string | null,
  params: { search?: string; departmentId?: string; status?: PayrollRecordStatus; page: number; size: number },
) {
  return useQuery({
    queryKey: payrollKeys.runRecords(runId ?? "", params),
    queryFn: () => payrollApi.listRunRecords(runId!, params),
    enabled: Boolean(runId),
  });
}

export function useRecordDetailQuery(recordId: string | null) {
  return useQuery({
    queryKey: payrollKeys.recordDetail(recordId ?? ""),
    queryFn: () => payrollApi.getRecordDetail(recordId!),
    enabled: Boolean(recordId),
  });
}

export function useAddAdjustmentMutation() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      recordId,
      payload,
    }: {
      recordId: string;
      payload: { adjustmentType: "EARNING" | "DEDUCTION"; label: string; amount: number; reason: string };
    }) => payrollApi.addAdjustment(recordId, payload),
    onSuccess: (_data, vars) => {
      qc.invalidateQueries({ queryKey: payrollKeys.recordDetail(vars.recordId) });
      qc.invalidateQueries({ queryKey: payrollKeys.runs() });
      qc.invalidateQueries({ queryKey: payrollKeys.all });
    },
  });
}

export function useRunPayslipsQuery(runId: string | null) {
  return useQuery({
    queryKey: payrollKeys.runPayslips(runId ?? ""),
    queryFn: () => payrollApi.listRunPayslips(runId!),
    enabled: Boolean(runId),
  });
}

export function useMyPayslipsQuery(page = 0, size = 12, enabled = true) {
  return useQuery({
    queryKey: payrollKeys.myPayslips(page, size),
    queryFn: () => payrollApi.listMyPayslips(page, size),
    enabled,
  });
}

export function useMyPayslipDetailQuery(payslipId: string | null) {
  return useQuery({
    queryKey: payrollKeys.myPayslipDetail(payslipId ?? ""),
    queryFn: () => payrollApi.getMyPayslipDetail(payslipId!),
    enabled: Boolean(payslipId),
  });
}

export function useSummaryReportQuery(runId: string | null) {
  return useQuery({
    queryKey: payrollKeys.summaryReport(runId ?? ""),
    queryFn: () => payrollApi.getSummaryReport(runId!),
    enabled: Boolean(runId),
  });
}

export function useDepartmentReportQuery(runId: string | null) {
  return useQuery({
    queryKey: payrollKeys.departmentReport(runId ?? ""),
    queryFn: () => payrollApi.getDepartmentReport(runId!),
    enabled: Boolean(runId),
  });
}

export function useMonthlyTrendReportQuery(enabled = true) {
  return useQuery({
    queryKey: payrollKeys.monthlyReport(),
    queryFn: () => payrollApi.getMonthlyTrendReport(),
    enabled,
  });
}
