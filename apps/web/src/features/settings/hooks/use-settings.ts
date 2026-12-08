import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type {
  AccountStatus,
  HolidayPayload,
  HolidayType,
  ThemePreference,
  UserRole,
} from "@/types/settings";
import { settingsApi } from "../api/settings-api";

export function useSettingsWorkspaceQuery() {
  return useQuery({
    queryKey: ["settings", "workspace"],
    queryFn: () => settingsApi.getWorkspace(),
  });
}

export function useHolidaysQuery(params?: {
  year?: number;
  includeArchived?: boolean;
  type?: HolidayType;
  search?: string;
}) {
  return useQuery({
    queryKey: ["settings", "holidays", params],
    queryFn: () => settingsApi.listHolidays(params),
  });
}

export function useAdminUsersQuery(enabled = true) {
  return useQuery({
    queryKey: ["settings", "users"],
    queryFn: () => settingsApi.listAdminUsers(),
    enabled,
  });
}

export function useSettingsAuditQuery(
  params: { section?: string; page: number; size: number },
  enabled = true,
) {
  return useQuery({
    queryKey: ["settings", "audit", params],
    queryFn: () => settingsApi.listAuditLogs(params),
    enabled,
  });
}

function useInvalidateSettings() {
  const qc = useQueryClient();
  return () => {
    qc.invalidateQueries({ queryKey: ["settings"] });
    qc.invalidateQueries({ queryKey: ["attendance"] });
    qc.invalidateQueries({ queryKey: ["payroll"] });
  };
}

export function useUpdateCompanyProfileMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: (payload: {
      companyName: string;
      logoUrl?: string;
      contactEmail?: string;
      contactPhone?: string;
      website?: string;
      address?: string;
    }) => settingsApi.updateCompanyProfile(payload),
    onSuccess: inv,
  });
}

export function useUpdateGeneralPreferencesMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: (payload: {
      timezone: string;
      currencyCode: string;
      dateFormat: string;
      financialYearStartMonth: number;
      excludeHolidaysFromLeave: boolean;
    }) => settingsApi.updateGeneralPreferences(payload),
    onSuccess: inv,
  });
}

export function useCreateHolidayMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: (payload: HolidayPayload) => settingsApi.createHoliday(payload),
    onSuccess: inv,
  });
}

export function useUpdateHolidayMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: HolidayPayload }) =>
      settingsApi.updateHoliday(id, payload),
    onSuccess: inv,
  });
}

export function useArchiveHolidayMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: (id: string) => settingsApi.archiveHoliday(id),
    onSuccess: inv,
  });
}

export function useRestoreHolidayMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: (id: string) => settingsApi.restoreHoliday(id),
    onSuccess: inv,
  });
}

export function useUpdatePersonalPreferencesMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: (payload: {
      themePreference: ThemePreference;
      emailNotificationsEnabled: boolean;
      notifyLeaveEvents: boolean;
      notifyAttendanceEvents: boolean;
      notifyPayrollEvents: boolean;
      notifyRecruitmentEvents: boolean;
      notifyDocumentEvents: boolean;
      notifyHelpdeskEvents: boolean;
    }) => settingsApi.updatePersonalPreferences(payload),
    onSuccess: inv,
  });
}

export function useUpdateUserStatusMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: ({
      id,
      status,
      reason,
    }: {
      id: string;
      status: AccountStatus;
      reason?: string;
    }) => settingsApi.updateUserStatus(id, status, reason),
    onSuccess: inv,
  });
}

export function useUpdateUserRoleMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: ({ id, role, reason }: { id: string; role: UserRole; reason?: string }) =>
      settingsApi.updateUserRole(id, role, reason),
    onSuccess: inv,
  });
}

export function useInitiatePasswordResetMutation() {
  const inv = useInvalidateSettings();
  return useMutation({
    mutationFn: (id: string) => settingsApi.initiatePasswordReset(id),
    onSuccess: inv,
  });
}
