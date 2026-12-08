import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { dashboardQueryKeys } from "@/features/dashboard/hooks/use-dashboard";
import { notificationsQueryKeys } from "@/features/notifications/hooks/use-notifications";
import type {
  AdminAttendanceQueryParams,
  AttendancePolicyPayload,
  AttendanceReportQueryParams,
  AttendanceSummaryQueryParams,
  CorrectAttendancePayload,
  MyAttendanceQueryParams,
} from "@/types/attendance";
import { attendanceApi } from "../api/attendance-api";

export const attendanceQueryKeys = {
  all: ["attendance"] as const,
  today: ["attendance", "my", "today"] as const,
  policy: ["attendance", "policy"] as const,
  myHistory: (params: MyAttendanceQueryParams) =>
    ["attendance", "my", "history", params] as const,
  adminList: (params: AdminAttendanceQueryParams) =>
    ["attendance", "admin", "list", params] as const,
  summary: (params: AttendanceSummaryQueryParams) =>
    ["attendance", "summary", params] as const,
  reports: (params: AttendanceReportQueryParams) =>
    ["attendance", "reports", params] as const,
};

export function useTodayAttendanceQuery(enabled = true) {
  return useQuery({
    queryKey: attendanceQueryKeys.today,
    queryFn: () => attendanceApi.getMyToday(),
    enabled,
  });
}

export function useMyAttendanceHistoryQuery(params: MyAttendanceQueryParams, enabled = true) {
  return useQuery({
    queryKey: attendanceQueryKeys.myHistory(params),
    queryFn: () => attendanceApi.getMyHistory(params),
    enabled,
  });
}

export function useAdminAttendanceQuery(params: AdminAttendanceQueryParams, enabled = true) {
  return useQuery({
    queryKey: attendanceQueryKeys.adminList(params),
    queryFn: () => attendanceApi.listAll(params),
    enabled,
  });
}

export function useAttendanceSummaryQuery(params: AttendanceSummaryQueryParams, enabled = true) {
  return useQuery({
    queryKey: attendanceQueryKeys.summary(params),
    queryFn: () => attendanceApi.getSummary(params),
    enabled,
  });
}

export function useAttendanceReportsQuery(params: AttendanceReportQueryParams, enabled = true) {
  return useQuery({
    queryKey: attendanceQueryKeys.reports(params),
    queryFn: () => attendanceApi.getReports(params),
    enabled,
  });
}

export function useAttendancePolicyQuery(enabled = true) {
  return useQuery({
    queryKey: attendanceQueryKeys.policy,
    queryFn: () => attendanceApi.getPolicy(),
    enabled,
  });
}

export function useCheckInMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (remarks?: string) => attendanceApi.checkIn(remarks),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: attendanceQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
    },
  });
}

export function useCheckOutMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (remarks?: string) => attendanceApi.checkOut(remarks),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: attendanceQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
    },
  });
}

export function useCorrectAttendanceMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: CorrectAttendancePayload }) =>
      attendanceApi.correctRecord(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: attendanceQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useUpdateAttendancePolicyMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: AttendancePolicyPayload) => attendanceApi.updatePolicy(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: attendanceQueryKeys.all });
    },
  });
}
