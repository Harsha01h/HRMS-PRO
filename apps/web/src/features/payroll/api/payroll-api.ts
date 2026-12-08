import { apiClient } from "@/lib/api-client";
import type {
  AssignEmployeeSalaryPayload,
  DepartmentPayrollReport,
  EmployeeCompensationOverview,
  EmployeeSalaryItem,
  MonthlyPayrollReport,
  PageResult,
  PayrollPolicy,
  PayrollRecordDetail,
  PayrollRecordItem,
  PayrollRecordStatus,
  PayrollRunItem,
  PayrollSummaryReport,
  PayslipDetail,
  PayslipItem,
  SalaryComponentItem,
  SalaryComponentPayload,
  SalaryStructureItem,
  SalaryStructurePayload,
  StructurePreview,
  UpdatePayrollPolicyPayload,
} from "@/types/payroll";

export const payrollApi = {
  async getPolicy() {
    const res = await apiClient.get<PayrollPolicy>("/payroll/policy");
    return res.data;
  },

  async updatePolicy(payload: UpdatePayrollPolicyPayload) {
    const res = await apiClient.put<PayrollPolicy>("/payroll/policy", payload);
    return res.data;
  },

  async listComponents() {
    const res = await apiClient.get<SalaryComponentItem[]>("/payroll/components");
    return res.data;
  },

  async createComponent(payload: SalaryComponentPayload) {
    const res = await apiClient.post<SalaryComponentItem>("/payroll/components", payload);
    return res.data;
  },

  async updateComponent(id: string, payload: SalaryComponentPayload) {
    const res = await apiClient.put<SalaryComponentItem>(`/payroll/components/${id}`, payload);
    return res.data;
  },

  async listStructures() {
    const res = await apiClient.get<SalaryStructureItem[]>("/payroll/structures");
    return res.data;
  },

  async createStructure(payload: SalaryStructurePayload) {
    const res = await apiClient.post<SalaryStructureItem>("/payroll/structures", payload);
    return res.data;
  },

  async updateStructure(id: string, payload: SalaryStructurePayload) {
    const res = await apiClient.put<SalaryStructureItem>(`/payroll/structures/${id}`, payload);
    return res.data;
  },

  async previewStructure(id: string, monthlyGross: number) {
    const res = await apiClient.post<StructurePreview>(`/payroll/structures/${id}/preview`, {
      monthlyGross,
    });
    return res.data;
  },

  async listEmployeeSalaries(activeOnly = true) {
    const res = await apiClient.get<EmployeeSalaryItem[]>("/payroll/employees", {
      params: { activeOnly },
    });
    return res.data;
  },

  async getEmployeeCompensation(employeeId: string) {
    const res = await apiClient.get<EmployeeCompensationOverview>(`/payroll/employees/${employeeId}`);
    return res.data;
  },

  async assignEmployeeSalary(employeeId: string, payload: AssignEmployeeSalaryPayload) {
    const res = await apiClient.post<EmployeeSalaryItem>(
      `/payroll/employees/${employeeId}/salaries`,
      payload,
    );
    return res.data;
  },

  async listRuns() {
    const res = await apiClient.get<PayrollRunItem[]>("/payroll/runs");
    return res.data;
  },

  async initiateRun(month: number, year: number, notes?: string) {
    const res = await apiClient.post<PayrollRunItem>("/payroll/runs", {
      month,
      year,
      notes: notes?.trim() || undefined,
    });
    return res.data;
  },

  async recalculateRun(runId: string) {
    const res = await apiClient.post<PayrollRunItem>(`/payroll/runs/${runId}/recalculate`);
    return res.data;
  },

  async approveRun(runId: string, notes?: string) {
    const res = await apiClient.post<PayrollRunItem>(`/payroll/runs/${runId}/approve`, {
      notes: notes?.trim() || undefined,
    });
    return res.data;
  },

  async finalizeRun(runId: string, notes?: string) {
    const res = await apiClient.post<PayrollRunItem>(`/payroll/runs/${runId}/finalize`, {
      notes: notes?.trim() || undefined,
    });
    return res.data;
  },

  async publishRunPayslips(runId: string) {
    const res = await apiClient.post<PayrollRunItem>(`/payroll/runs/${runId}/publish-payslips`);
    return res.data;
  },

  async cancelRun(runId: string, notes?: string) {
    const res = await apiClient.post<PayrollRunItem>(`/payroll/runs/${runId}/cancel`, {
      notes: notes?.trim() || undefined,
    });
    return res.data;
  },

  async listRunRecords(
    runId: string,
    params: { search?: string; departmentId?: string; status?: PayrollRecordStatus; page: number; size: number },
  ) {
    const res = await apiClient.get<PageResult<PayrollRecordItem>>(`/payroll/runs/${runId}/records`, {
      params: {
        search: params.search?.trim() || undefined,
        departmentId: params.departmentId || undefined,
        status: params.status || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async getRecordDetail(recordId: string) {
    const res = await apiClient.get<PayrollRecordDetail>(`/payroll/records/${recordId}`);
    return res.data;
  },

  async addAdjustment(
    recordId: string,
    payload: { adjustmentType: "EARNING" | "DEDUCTION"; label: string; amount: number; reason: string },
  ) {
    const res = await apiClient.post<PayrollRecordDetail>(`/payroll/records/${recordId}/adjustments`, payload);
    return res.data;
  },

  async listRunPayslips(runId: string) {
    const res = await apiClient.get<PayslipItem[]>(`/payroll/runs/${runId}/payslips`);
    return res.data;
  },

  async listMyPayslips(page = 0, size = 12) {
    const res = await apiClient.get<PageResult<PayslipItem>>("/payroll/my/payslips", {
      params: { page, size },
    });
    return res.data;
  },

  async getMyPayslipDetail(payslipId: string) {
    const res = await apiClient.get<PayslipDetail>(`/payroll/my/payslips/${payslipId}`);
    return res.data;
  },

  async downloadMyPayslipPdf(payslipId: string) {
    const res = await apiClient.get<Blob>(`/payroll/my/payslips/${payslipId}/pdf`, {
      responseType: "blob",
    });
    return res.data;
  },

  async downloadAdminPayslipPdf(payslipId: string) {
    const res = await apiClient.get<Blob>(`/payroll/payslips/${payslipId}/pdf`, {
      responseType: "blob",
    });
    return res.data;
  },

  async getSummaryReport(runId: string) {
    const res = await apiClient.get<PayrollSummaryReport>("/payroll/reports/summary", {
      params: { runId },
    });
    return res.data;
  },

  async getDepartmentReport(runId: string) {
    const res = await apiClient.get<DepartmentPayrollReport[]>("/payroll/reports/department-wise", {
      params: { runId },
    });
    return res.data;
  },

  async getMonthlyTrendReport() {
    const res = await apiClient.get<MonthlyPayrollReport[]>("/payroll/reports/monthly");
    return res.data;
  },

  async exportCsv(runId: string) {
    const res = await apiClient.get<Blob>("/payroll/reports/export-csv", {
      params: { runId },
      responseType: "blob",
    });
    return res.data;
  },
};
