import { apiClient } from "@/lib/api-client";
import type { EmploymentStatus } from "@/types/employee";
import type {
  TeamAttendanceResponse,
  TeamHierarchyResponse,
  TeamLeaveResponse,
  TeamMemberItem,
  TeamSummary,
} from "@/types/team";

export const teamApi = {
  async listMembers(params?: {
    search?: string;
    employmentStatus?: EmploymentStatus;
    departmentId?: string;
    directOnly?: boolean;
  }) {
    const res = await apiClient.get<TeamMemberItem[]>("/team", {
      params: {
        search: params?.search?.trim() || undefined,
        employmentStatus: params?.employmentStatus || undefined,
        departmentId: params?.departmentId || undefined,
        directOnly: params?.directOnly || undefined,
      },
    });
    return res.data;
  },

  async getSummary() {
    const res = await apiClient.get<TeamSummary>("/team/summary");
    return res.data;
  },

  async getHierarchy() {
    const res = await apiClient.get<TeamHierarchyResponse>("/team/hierarchy");
    return res.data;
  },

  async getAttendance(startDate?: string, endDate?: string) {
    const res = await apiClient.get<TeamAttendanceResponse>("/team/attendance", {
      params: {
        startDate: startDate || undefined,
        endDate: endDate || undefined,
      },
    });
    return res.data;
  },

  async getLeaves(startDate?: string, endDate?: string) {
    const res = await apiClient.get<TeamLeaveResponse>("/team/leaves", {
      params: {
        startDate: startDate || undefined,
        endDate: endDate || undefined,
      },
    });
    return res.data;
  },
};
