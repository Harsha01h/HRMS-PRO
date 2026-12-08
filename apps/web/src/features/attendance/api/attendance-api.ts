import { apiClient } from "@/lib/api-client";
import type {
  AdminAttendanceQueryParams,
  AttendancePageResponse,
  AttendancePolicy,
  AttendancePolicyPayload,
  AttendanceRecord,
  AttendanceReportQueryParams,
  AttendanceReportResponse,
  AttendanceSummary,
  AttendanceSummaryQueryParams,
  CorrectAttendancePayload,
  MyAttendanceQueryParams,
  TodayAttendance,
} from "@/types/attendance";

export const attendanceApi = {
  async checkIn(remarks?: string) {
    const response = await apiClient.post<AttendanceRecord>("/attendance/check-in", {
      remarks: remarks?.trim() || undefined,
    });
    return response.data;
  },

  async checkOut(remarks?: string) {
    const response = await apiClient.post<AttendanceRecord>("/attendance/check-out", {
      remarks: remarks?.trim() || undefined,
    });
    return response.data;
  },

  async getMyToday() {
    const response = await apiClient.get<TodayAttendance>("/attendance/my/today");
    return response.data;
  },

  async getMyHistory(params: MyAttendanceQueryParams) {
    const response = await apiClient.get<AttendancePageResponse<AttendanceRecord>>(
      "/attendance/my",
      {
        params: {
          startDate: params.startDate || undefined,
          endDate: params.endDate || undefined,
          year: params.year || undefined,
          month: params.month || undefined,
          status: params.status && params.status !== "ALL" ? params.status : undefined,
          page: params.page,
          size: params.size,
          sortBy: params.sortBy,
          sortDir: params.sortDir,
        },
      },
    );
    return response.data;
  },

  async listAll(params: AdminAttendanceQueryParams) {
    const response = await apiClient.get<AttendancePageResponse<AttendanceRecord>>(
      "/attendance",
      {
        params: {
          search: params.search?.trim() || undefined,
          departmentId:
            params.departmentId && params.departmentId !== "ALL"
              ? params.departmentId
              : undefined,
          employeeId: params.employeeId || undefined,
          status: params.status && params.status !== "ALL" ? params.status : undefined,
          startDate: params.startDate || undefined,
          endDate: params.endDate || undefined,
          year: params.year || undefined,
          month: params.month || undefined,
          page: params.page,
          size: params.size,
          sortBy: params.sortBy,
          sortDir: params.sortDir,
        },
      },
    );
    return response.data;
  },

  async getById(id: string) {
    const response = await apiClient.get<AttendanceRecord>(`/attendance/${id}`);
    return response.data;
  },

  async correctRecord(id: string, payload: CorrectAttendancePayload) {
    const response = await apiClient.put<AttendanceRecord>(`/attendance/${id}`, payload);
    return response.data;
  },

  async getSummary(params: AttendanceSummaryQueryParams) {
    const response = await apiClient.get<AttendanceSummary>("/attendance/summary", {
      params: {
        startDate: params.startDate || undefined,
        endDate: params.endDate || undefined,
        year: params.year || undefined,
        month: params.month || undefined,
        departmentId:
          params.departmentId && params.departmentId !== "ALL"
            ? params.departmentId
            : undefined,
        employeeId: params.employeeId || undefined,
      },
    });
    return response.data;
  },

  async getReports(params: AttendanceReportQueryParams) {
    const response = await apiClient.get<AttendanceReportResponse>("/attendance/reports", {
      params: {
        startDate: params.startDate || undefined,
        endDate: params.endDate || undefined,
        year: params.year || undefined,
        month: params.month || undefined,
        departmentId:
          params.departmentId && params.departmentId !== "ALL"
            ? params.departmentId
            : undefined,
        search: params.search?.trim() || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return response.data;
  },

  async getPolicy() {
    const response = await apiClient.get<AttendancePolicy>("/attendance/policy");
    return response.data;
  },

  async updatePolicy(payload: AttendancePolicyPayload) {
    const response = await apiClient.put<AttendancePolicy>("/attendance/policy", payload);
    return response.data;
  },
};
