import { apiClient } from "@/lib/api-client";
import type {
  Department,
  DepartmentEmployee,
  DepartmentListParams,
  DepartmentPageResponse,
  DepartmentPayload,
} from "@/types/department";

export const departmentsApi = {
  async list(params: DepartmentListParams) {
    const response = await apiClient.get<DepartmentPageResponse>("/departments", {
      params: {
        search: params.search?.trim() || undefined,
        status: params.status && params.status !== "ALL" ? params.status : undefined,
        page: params.page,
        size: params.size,
        sortBy: params.sortBy,
        sortDir: params.sortDir,
      },
    });
    return response.data;
  },

  async getById(id: string) {
    const response = await apiClient.get<Department>(`/departments/${id}`);
    return response.data;
  },

  async getEmployees(id: string) {
    const response = await apiClient.get<DepartmentEmployee[]>(`/departments/${id}/employees`);
    return response.data;
  },

  async create(payload: DepartmentPayload) {
    const response = await apiClient.post<Department>("/departments", payload);
    return response.data;
  },

  async update(id: string, payload: DepartmentPayload) {
    const response = await apiClient.put<Department>(`/departments/${id}`, payload);
    return response.data;
  },

  async updateHead(id: string, departmentHeadId: string | null) {
    const response = await apiClient.patch<Department>(`/departments/${id}/head`, {
      departmentHeadId,
    });
    return response.data;
  },

  async remove(id: string) {
    await apiClient.delete(`/departments/${id}`);
  },
};
