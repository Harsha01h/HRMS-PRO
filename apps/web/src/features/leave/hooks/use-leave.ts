import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { attendanceQueryKeys } from "@/features/attendance/hooks/use-attendance";
import { dashboardQueryKeys } from "@/features/dashboard/hooks/use-dashboard";
import { notificationsQueryKeys } from "@/features/notifications/hooks/use-notifications";
import type {
  AdjustLeaveBalancePayload,
  AdminLeaveQueryParams,
  CreateLeavePayload,
  LeaveBalanceQueryParams,
  LeaveTypePayload,
  MyLeaveQueryParams,
  PendingLeaveQueryParams,
} from "@/types/leave";
import { leaveApi } from "../api/leave-api";

export const leaveQueryKeys = {
  all: ["leave"] as const,
  types: (includeInactive: boolean) => ["leave", "types", includeInactive] as const,
  myBalances: (year?: number) => ["leave", "my", "balances", year ?? "current"] as const,
  myRequests: (params: MyLeaveQueryParams) => ["leave", "my", "requests", params] as const,
  pending: (params: PendingLeaveQueryParams) => ["leave", "pending", params] as const,
  adminList: (params: AdminLeaveQueryParams) => ["leave", "admin", "requests", params] as const,
  balances: (params: LeaveBalanceQueryParams) => ["leave", "balances", params] as const,
};

export function useLeaveTypesQuery(includeInactive = false) {
  return useQuery({
    queryKey: leaveQueryKeys.types(includeInactive),
    queryFn: () => leaveApi.listLeaveTypes(includeInactive),
  });
}

export function useMyLeaveBalancesQuery(year?: number) {
  return useQuery({
    queryKey: leaveQueryKeys.myBalances(year),
    queryFn: () => leaveApi.getMyBalances(year),
  });
}

export function useMyLeaveRequestsQuery(params: MyLeaveQueryParams) {
  return useQuery({
    queryKey: leaveQueryKeys.myRequests(params),
    queryFn: () => leaveApi.listMy(params),
  });
}

export function usePendingLeaveRequestsQuery(params: PendingLeaveQueryParams, enabled = true) {
  return useQuery({
    queryKey: leaveQueryKeys.pending(params),
    queryFn: () => leaveApi.listPending(params),
    enabled,
  });
}

export function useAdminLeaveRequestsQuery(params: AdminLeaveQueryParams, enabled = true) {
  return useQuery({
    queryKey: leaveQueryKeys.adminList(params),
    queryFn: () => leaveApi.listAll(params),
    enabled,
  });
}

export function useLeaveBalancesQuery(params: LeaveBalanceQueryParams, enabled = true) {
  return useQuery({
    queryKey: leaveQueryKeys.balances(params),
    queryFn: () => leaveApi.listBalances(params),
    enabled,
  });
}

export function useApplyLeaveMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: CreateLeavePayload) => leaveApi.apply(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useCancelLeaveMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason?: string }) =>
      leaveApi.cancel(id, reason),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: attendanceQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useApproveLeaveMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, comments }: { id: string; comments?: string }) =>
      leaveApi.approve(id, comments),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: attendanceQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useRejectLeaveMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, comments }: { id: string; comments: string }) =>
      leaveApi.reject(id, comments),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useCreateLeaveTypeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: LeaveTypePayload) => leaveApi.createLeaveType(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveQueryKeys.all });
    },
  });
}

export function useUpdateLeaveTypeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: LeaveTypePayload }) =>
      leaveApi.updateLeaveType(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveQueryKeys.all });
    },
  });
}

export function useAdjustLeaveBalanceMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: AdjustLeaveBalancePayload }) =>
      leaveApi.adjustBalance(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: leaveQueryKeys.all });
    },
  });
}
