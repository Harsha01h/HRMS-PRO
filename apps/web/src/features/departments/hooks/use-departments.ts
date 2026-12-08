import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { dashboardQueryKeys } from "@/features/dashboard/hooks/use-dashboard";
import { notificationsQueryKeys } from "@/features/notifications/hooks/use-notifications";
import { usersQueryKey } from "@/features/users/hooks/use-users-query";
import type { DepartmentListParams, DepartmentPayload } from "@/types/department";
import { departmentsApi } from "../api/departments-api";

export const departmentsQueryKeys = {
  all: ["departments"] as const,
  list: (params: DepartmentListParams) => ["departments", "list", params] as const,
  detail: (id: string) => ["departments", "detail", id] as const,
  employees: (id: string) => ["departments", "employees", id] as const,
};

export function useDepartmentsQuery(params: DepartmentListParams) {
  return useQuery({
    queryKey: departmentsQueryKeys.list(params),
    queryFn: () => departmentsApi.list(params),
  });
}

export function useDepartmentQuery(id: string | null) {
  return useQuery({
    queryKey: departmentsQueryKeys.detail(id ?? "none"),
    queryFn: () => departmentsApi.getById(id!),
    enabled: Boolean(id),
  });
}

export function useDepartmentEmployeesQuery(id: string | null, enabled: boolean) {
  return useQuery({
    queryKey: departmentsQueryKeys.employees(id ?? "none"),
    queryFn: () => departmentsApi.getEmployees(id!),
    enabled: Boolean(id) && enabled,
    retry: false,
  });
}

export function useCreateDepartmentMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (payload: DepartmentPayload) => departmentsApi.create(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
    },
  });
}

export function useUpdateDepartmentMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: DepartmentPayload }) =>
      departmentsApi.update(id, payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: usersQueryKey });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
    },
  });
}

export function useUpdateDepartmentHeadMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ id, departmentHeadId }: { id: string; departmentHeadId: string | null }) =>
      departmentsApi.updateHead(id, departmentHeadId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: dashboardQueryKeys.all });
      queryClient.invalidateQueries({ queryKey: notificationsQueryKeys.all });
    },
  });
}

export function useDeleteDepartmentMutation() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => departmentsApi.remove(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: departmentsQueryKeys.all });
    },
  });
}
