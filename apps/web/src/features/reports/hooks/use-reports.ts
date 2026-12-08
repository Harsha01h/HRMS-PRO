import { useQuery } from "@tanstack/react-query";
import type { ReportFilterParams } from "@/types/reports";
import { executiveReportsApi } from "../api/reports-api";

export function useReportAccessQuery() {
  return useQuery({
    queryKey: ["executive-reports", "access"],
    queryFn: () => executiveReportsApi.getAccessMetadata(),
  });
}

export function useExecutiveOverviewQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "overview", params],
    queryFn: () => executiveReportsApi.getOverview(params),
    enabled,
  });
}

export function useWorkforceReportQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "workforce", params],
    queryFn: () => executiveReportsApi.getWorkforce(params),
    enabled,
  });
}

export function useDepartmentReportQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "departments", params],
    queryFn: () => executiveReportsApi.getDepartments(params),
    enabled,
  });
}

export function useAttendanceAnalyticsQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "attendance", params],
    queryFn: () => executiveReportsApi.getAttendance(params),
    enabled,
  });
}

export function useLeaveAnalyticsQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "leave", params],
    queryFn: () => executiveReportsApi.getLeave(params),
    enabled,
  });
}

export function usePayrollAnalyticsQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "payroll", params],
    queryFn: () => executiveReportsApi.getPayroll(params),
    enabled,
  });
}

export function useRecruitmentAnalyticsQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "recruitment", params],
    queryFn: () => executiveReportsApi.getRecruitment(params),
    enabled,
  });
}

export function useDocumentAnalyticsQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "documents", params],
    queryFn: () => executiveReportsApi.getDocuments(params),
    enabled,
  });
}

export function useHelpdeskAnalyticsQuery(params: ReportFilterParams, enabled = true) {
  return useQuery({
    queryKey: ["executive-reports", "helpdesk", params],
    queryFn: () => executiveReportsApi.getHelpdesk(params),
    enabled,
  });
}
