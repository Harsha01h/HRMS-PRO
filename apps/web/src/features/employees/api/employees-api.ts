import { apiClient } from "@/lib/api-client";
import type {
  Employee,
  EmployeeListParams,
  EmployeePageResponse,
  EmployeePayload,
  EmployeeProfile,
  EmploymentStatus,
  SelfProfilePayload,
} from "@/types/employee";

export const employeesApi = {
  async list(params: EmployeeListParams) {
    const response = await apiClient.get<EmployeePageResponse>("/employees", {
      params: {
        search: params.search?.trim() || undefined,
        departmentId:
          params.departmentId && params.departmentId !== "ALL"
            ? params.departmentId
            : undefined,
        designation: params.designation?.trim() || undefined,
        employmentType:
          params.employmentType && params.employmentType !== "ALL"
            ? params.employmentType
            : undefined,
        employmentStatus:
          params.employmentStatus && params.employmentStatus !== "ALL"
            ? params.employmentStatus
            : undefined,
        joinedFrom: params.joinedFrom || undefined,
        joinedTo: params.joinedTo || undefined,
        page: params.page,
        size: params.size,
        sortBy: params.sortBy,
        sortDir: params.sortDir,
      },
    });
    return response.data;
  },

  async getById(id: string) {
    const response = await apiClient.get<Employee>(`/employees/${id}`);
    return response.data;
  },

  async getProfile(id: string) {
    const response = await apiClient.get<EmployeeProfile>(`/employees/${id}/profile`);
    return response.data;
  },

  async getMyProfile() {
    const response = await apiClient.get<EmployeeProfile>("/employees/me/profile");
    return response.data;
  },

  async updateMyProfile(payload: SelfProfilePayload) {
    const response = await apiClient.put<EmployeeProfile>("/employees/me/profile", payload);
    return response.data;
  },

  async create(payload: EmployeePayload) {
    const response = await apiClient.post<Employee>("/employees", payload);
    return response.data;
  },

  async update(id: string, payload: EmployeePayload) {
    const response = await apiClient.put<Employee>(`/employees/${id}`, payload);
    return response.data;
  },

  async updateStatus(id: string, employmentStatus: EmploymentStatus) {
    const response = await apiClient.patch<Employee>(`/employees/${id}/status`, {
      employmentStatus,
    });
    return response.data;
  },

  async deactivate(id: string) {
    await apiClient.delete(`/employees/${id}`);
  },
};
