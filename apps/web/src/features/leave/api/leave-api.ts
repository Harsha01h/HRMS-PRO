import { apiClient } from "@/lib/api-client";
import type {
  AdjustLeaveBalancePayload,
  AdminLeaveQueryParams,
  CreateLeavePayload,
  LeaveBalance,
  LeaveBalanceQueryParams,
  LeavePageResponse,
  LeaveRequestItem,
  LeaveType,
  LeaveTypePayload,
  MyLeaveQueryParams,
  PendingLeaveQueryParams,
} from "@/types/leave";

export const leaveApi = {
  async apply(payload: CreateLeavePayload) {
    const response = await apiClient.post<LeaveRequestItem>("/leaves", payload);
    return response.data;
  },

  async listMy(params: MyLeaveQueryParams) {
    const response = await apiClient.get<LeavePageResponse<LeaveRequestItem>>("/leaves/my", {
      params: {
        status: params.status && params.status !== "ALL" ? params.status : undefined,
        leaveTypeId:
          params.leaveTypeId && params.leaveTypeId !== "ALL" ? params.leaveTypeId : undefined,
        startDate: params.startDate || undefined,
        endDate: params.endDate || undefined,
        search: params.search?.trim() || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return response.data;
  },

  async getMyBalances(year?: number) {
    const response = await apiClient.get<LeaveBalance[]>("/leaves/my/balance", {
      params: { year: year || undefined },
    });
    return response.data;
  },

  async cancel(id: string, reason?: string) {
    const response = await apiClient.post<LeaveRequestItem>(`/leaves/${id}/cancel`, {
      reason: reason?.trim() || undefined,
    });
    return response.data;
  },

  async listPending(params: PendingLeaveQueryParams) {
    const response = await apiClient.get<LeavePageResponse<LeaveRequestItem>>(
      "/leaves/pending",
      {
        params: {
          search: params.search?.trim() || undefined,
          departmentId:
            params.departmentId && params.departmentId !== "ALL"
              ? params.departmentId
              : undefined,
          leaveTypeId:
            params.leaveTypeId && params.leaveTypeId !== "ALL"
              ? params.leaveTypeId
              : undefined,
          page: params.page,
          size: params.size,
        },
      },
    );
    return response.data;
  },

  async listAll(params: AdminLeaveQueryParams) {
    const response = await apiClient.get<LeavePageResponse<LeaveRequestItem>>("/leaves", {
      params: {
        search: params.search?.trim() || undefined,
        employeeId: params.employeeId || undefined,
        departmentId:
          params.departmentId && params.departmentId !== "ALL"
            ? params.departmentId
            : undefined,
        leaveTypeId:
          params.leaveTypeId && params.leaveTypeId !== "ALL"
            ? params.leaveTypeId
            : undefined,
        status: params.status && params.status !== "ALL" ? params.status : undefined,
        startDate: params.startDate || undefined,
        endDate: params.endDate || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return response.data;
  },

  async getById(id: string) {
    const response = await apiClient.get<LeaveRequestItem>(`/leaves/${id}`);
    return response.data;
  },

  async approve(id: string, comments?: string) {
    const response = await apiClient.post<LeaveRequestItem>(`/leaves/${id}/approve`, {
      comments: comments?.trim() || undefined,
    });
    return response.data;
  },

  async reject(id: string, comments: string) {
    const response = await apiClient.post<LeaveRequestItem>(`/leaves/${id}/reject`, {
      comments: comments.trim(),
    });
    return response.data;
  },

  async listLeaveTypes(includeInactive = false) {
    const response = await apiClient.get<LeaveType[]>("/leave-types", {
      params: { includeInactive },
    });
    return response.data;
  },

  async createLeaveType(payload: LeaveTypePayload) {
    const response = await apiClient.post<LeaveType>("/leave-types", payload);
    return response.data;
  },

  async updateLeaveType(id: string, payload: LeaveTypePayload) {
    const response = await apiClient.put<LeaveType>(`/leave-types/${id}`, payload);
    return response.data;
  },

  async listBalances(params: LeaveBalanceQueryParams) {
    const response = await apiClient.get<LeavePageResponse<LeaveBalance>>("/leave-balances", {
      params: {
        search: params.search?.trim() || undefined,
        employeeId: params.employeeId || undefined,
        departmentId:
          params.departmentId && params.departmentId !== "ALL"
            ? params.departmentId
            : undefined,
        leaveTypeId:
          params.leaveTypeId && params.leaveTypeId !== "ALL"
            ? params.leaveTypeId
            : undefined,
        year: params.year || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return response.data;
  },

  async adjustBalance(id: string, payload: AdjustLeaveBalancePayload) {
    const response = await apiClient.put<LeaveBalance>(`/leave-balances/${id}`, payload);
    return response.data;
  },
};
