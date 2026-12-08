import { apiClient } from "@/lib/api-client";
import type {
  ActivityFeedPageResponse,
  AttendanceTrends,
  DashboardSummary,
  DepartmentDistributionItem,
  EmployeeGrowthResponse,
  LeaveSummaryDashboard,
  UpcomingEventItem,
} from "@/types/dashboard";

export const dashboardApi = {
  async getSummary() {
    const response = await apiClient.get<DashboardSummary>("/dashboard/summary");
    return response.data;
  },

  async getAttendanceTrends(params: {
    startDate?: string;
    endDate?: string;
    days?: number;
  }) {
    const response = await apiClient.get<AttendanceTrends>("/dashboard/attendance-trends", {
      params: {
        startDate: params.startDate || undefined,
        endDate: params.endDate || undefined,
        days: params.days || undefined,
      },
    });
    return response.data;
  },

  async getLeaveSummary(params?: { startDate?: string; endDate?: string }) {
    const response = await apiClient.get<LeaveSummaryDashboard>("/dashboard/leave-summary", {
      params: {
        startDate: params?.startDate || undefined,
        endDate: params?.endDate || undefined,
      },
    });
    return response.data;
  },

  async getDepartmentDistribution() {
    const response = await apiClient.get<DepartmentDistributionItem[]>(
      "/dashboard/department-distribution",
    );
    return response.data;
  },

  async getEmployeeGrowth(months = 6) {
    const response = await apiClient.get<EmployeeGrowthResponse>("/dashboard/employee-growth", {
      params: { months },
    });
    return response.data;
  },

  async getRecentActivity(page = 0, size = 8) {
    const response = await apiClient.get<ActivityFeedPageResponse>(
      "/dashboard/recent-activity",
      {
        params: { page, size },
      },
    );
    return response.data;
  },

  async getUpcomingEvents(days = 30) {
    const response = await apiClient.get<UpcomingEventItem[]>("/dashboard/upcoming-events", {
      params: { days },
    });
    return response.data;
  },
};
