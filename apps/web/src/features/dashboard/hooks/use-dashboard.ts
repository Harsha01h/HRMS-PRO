import { useQuery } from "@tanstack/react-query";
import { useAppSelector } from "@/app/hooks";
import { env } from "@/config/env";
import { selectSession } from "@/features/auth/selectors";
import { dashboardApi } from "../api/dashboard-api";

export const dashboardQueryKeys = {
  all: ["dashboard"] as const,
  summary: ["dashboard", "summary"] as const,
  attendanceTrends: (days: number, startDate?: string, endDate?: string) =>
    ["dashboard", "attendance-trends", days, startDate ?? "", endDate ?? ""] as const,
  leaveSummary: ["dashboard", "leave-summary"] as const,
  departmentDistribution: ["dashboard", "department-distribution"] as const,
  employeeGrowth: (months: number) => ["dashboard", "employee-growth", months] as const,
  recentActivity: (page: number, size: number) =>
    ["dashboard", "recent-activity", page, size] as const,
  upcomingEvents: (days: number) => ["dashboard", "upcoming-events", days] as const,
};

export function useDashboardSummaryQuery() {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: dashboardQueryKeys.summary,
    queryFn: () => dashboardApi.getSummary(),
    enabled: isAuthenticated,
    refetchInterval: isAuthenticated ? env.dashboardPollIntervalMs : false,
    refetchIntervalInBackground: false,
    refetchOnWindowFocus: true,
    staleTime: 20_000,
  });
}

export function useDashboardAttendanceTrendsQuery(
  days: number,
  startDate?: string,
  endDate?: string,
) {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: dashboardQueryKeys.attendanceTrends(days, startDate, endDate),
    queryFn: () =>
      dashboardApi.getAttendanceTrends({
        days: startDate || endDate ? undefined : days,
        startDate,
        endDate,
      }),
    enabled: isAuthenticated,
    refetchIntervalInBackground: false,
    refetchOnWindowFocus: true,
    staleTime: 20_000,
  });
}

export function useDashboardLeaveSummaryQuery() {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: dashboardQueryKeys.leaveSummary,
    queryFn: () => dashboardApi.getLeaveSummary(),
    enabled: isAuthenticated,
    refetchIntervalInBackground: false,
    refetchOnWindowFocus: true,
    staleTime: 20_000,
  });
}

export function useDashboardDepartmentDistributionQuery(enabled: boolean) {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: dashboardQueryKeys.departmentDistribution,
    queryFn: () => dashboardApi.getDepartmentDistribution(),
    enabled: isAuthenticated && enabled,
    staleTime: 30_000,
  });
}

export function useDashboardEmployeeGrowthQuery(months: number, enabled: boolean) {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: dashboardQueryKeys.employeeGrowth(months),
    queryFn: () => dashboardApi.getEmployeeGrowth(months),
    enabled: isAuthenticated && enabled,
    staleTime: 30_000,
  });
}

export function useDashboardRecentActivityQuery(page = 0, size = 8) {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: dashboardQueryKeys.recentActivity(page, size),
    queryFn: () => dashboardApi.getRecentActivity(page, size),
    enabled: isAuthenticated,
    refetchInterval: isAuthenticated ? env.dashboardPollIntervalMs : false,
    refetchIntervalInBackground: false,
    refetchOnWindowFocus: true,
    staleTime: 20_000,
  });
}

export function useDashboardUpcomingEventsQuery(days = 30) {
  const session = useAppSelector(selectSession);
  const isAuthenticated = Boolean(session?.accessToken);

  return useQuery({
    queryKey: dashboardQueryKeys.upcomingEvents(days),
    queryFn: () => dashboardApi.getUpcomingEvents(days),
    enabled: isAuthenticated,
    staleTime: 30_000,
  });
}
