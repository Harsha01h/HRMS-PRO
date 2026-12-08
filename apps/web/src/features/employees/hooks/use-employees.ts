import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { dashboardQueryKeys } from "@/features/dashboard/hooks/use-dashboard";
import { departmentsQueryKeys } from "@/features/departments/hooks/use-departments";
import { notificationsQueryKeys } from "@/features/notifications/hooks/use-notifications";
import { usersQueryKey } from "@/features/users/hooks/use-users-query";
import type {
  EmployeeListParams,
  EmployeePayload,
  EmploymentStatus,
  SelfProfilePayload,
} from "@/types/employee";
import { employeesApi } from "../api/employees-api";

export const employeesQueryKeys = {
  all: ["employees"] as const,
  list: (params: EmployeeListParams) => ["employees", "list", params] as const,
  detail: (id: string) => ["employees", "detail", id] as const,
  myProfile: ["employees", "me", "profile"] as const,
};

export function useEmployeesQuery(params: EmployeeListParams, enabled = true) {
  return useQuery({
    queryKey: employeesQueryKeys.list(params),
    queryFn: () => employeesApi.list(params),
    enabled,
  });
}

export function useEmployeeQuery(id: string | null) {
  return useQuery({
    queryKey: employeesQueryKeys.detail(id ?? "none"),
    queryFn: () => employeesApi.getById(id!),
    enabled: Boolean(id),
  });
}

export function useMyEmployeeProfileQuery() {
  return useQuery({
    queryKey: employeesQueryKeys.myProfile,
    queryFn: () => employeesApi.getMyProfile(),
  });
}

export function useCreateEmployeeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: EmployeePayload) => employeesApi.create(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: employeesQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: usersQueryKey });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useUpdateEmployeeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: EmployeePayload }) =>
      employeesApi.update(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: employeesQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: usersQueryKey });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useUpdateEmployeeStatusMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, employmentStatus }: { id: string; employmentStatus: EmploymentStatus }) =>
      employeesApi.updateStatus(id, employmentStatus),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: employeesQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: usersQueryKey });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useDeactivateEmployeeMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => employeesApi.deactivate(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: employeesQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: usersQueryKey });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useUpdateSelfProfileMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: SelfProfilePayload) => employeesApi.updateMyProfile(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: employeesQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: usersQueryKey });
    },
  });
}
