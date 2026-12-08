import { apiClient } from "@/lib/api-client";
import type {
  AttendanceAnalyticsReport,
  DepartmentReport,
  DocumentAnalyticsReport,
  ExecutiveOverview,
  ExecutiveReportType,
  HelpdeskAnalyticsReport,
  LeaveAnalyticsReport,
  PayrollAnalyticsReport,
  RecruitmentAnalyticsReport,
  ReportAccessMetadata,
  ReportFilterParams,
  WorkforceReport,
} from "@/types/reports";

function buildQueryParams(params: ReportFilterParams) {
  return {
    startDate: params.startDate || undefined,
    endDate: params.endDate || undefined,
    granularity: params.granularity,
    departmentId: params.departmentId || undefined,
    employeeId: params.employeeId || undefined,
  };
}

export const executiveReportsApi = {
  async getAccessMetadata() {
    const res = await apiClient.get<ReportAccessMetadata>("/reports/access");
    return res.data;
  },

  async getOverview(params: ReportFilterParams) {
    const res = await apiClient.get<ExecutiveOverview>("/reports/overview", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async getWorkforce(params: ReportFilterParams) {
    const res = await apiClient.get<WorkforceReport>("/reports/workforce", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async getDepartments(params: ReportFilterParams) {
    const res = await apiClient.get<DepartmentReport>("/reports/departments", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async getAttendance(params: ReportFilterParams) {
    const res = await apiClient.get<AttendanceAnalyticsReport>("/reports/attendance", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async getLeave(params: ReportFilterParams) {
    const res = await apiClient.get<LeaveAnalyticsReport>("/reports/leave", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async getPayroll(params: ReportFilterParams) {
    const res = await apiClient.get<PayrollAnalyticsReport>("/reports/payroll", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async getRecruitment(params: ReportFilterParams) {
    const res = await apiClient.get<RecruitmentAnalyticsReport>("/reports/recruitment", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async getDocuments(params: ReportFilterParams) {
    const res = await apiClient.get<DocumentAnalyticsReport>("/reports/documents", {
      params: {
        departmentId: params.departmentId || undefined,
        employeeId: params.employeeId || undefined,
      },
    });
    return res.data;
  },

  async getHelpdesk(params: ReportFilterParams) {
    const res = await apiClient.get<HelpdeskAnalyticsReport>("/reports/helpdesk", {
      params: buildQueryParams(params),
    });
    return res.data;
  },

  async exportReport(
    format: "csv" | "pdf",
    reportType: ExecutiveReportType,
    params: ReportFilterParams,
  ) {
    const res = await apiClient.get<Blob>(`/reports/export/${format}`, {
      params: {
        reportType,
        ...buildQueryParams(params),
      },
      responseType: "blob",
    });
    return res.data;
  },
};
