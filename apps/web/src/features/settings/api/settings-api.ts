import { apiClient } from "@/lib/api-client";
import type { PageResult } from "@/types/payroll";
import type {
  AccountStatus,
  AdminUserItem,
  CompanyProfileSetting,
  HolidayItem,
  HolidayPayload,
  HolidayType,
  SettingsAuditLogItem,
  SettingsWorkspace,
  ThemePreference,
  UserPreferenceItem,
  UserRole,
} from "@/types/settings";

export const settingsApi = {
  async getWorkspace() {
    const res = await apiClient.get<SettingsWorkspace>("/settings");
    return res.data;
  },

  async updateCompanyProfile(payload: {
    companyName: string;
    logoUrl?: string;
    contactEmail?: string;
    contactPhone?: string;
    website?: string;
    address?: string;
  }) {
    const res = await apiClient.put<CompanyProfileSetting>("/settings/company", payload);
    return res.data;
  },

  async updateGeneralPreferences(payload: {
    timezone: string;
    currencyCode: string;
    dateFormat: string;
    financialYearStartMonth: number;
    excludeHolidaysFromLeave: boolean;
  }) {
    const res = await apiClient.put<CompanyProfileSetting>("/settings/general", payload);
    return res.data;
  },

  async listHolidays(params?: {
    year?: number;
    includeArchived?: boolean;
    type?: HolidayType;
    search?: string;
  }) {
    const res = await apiClient.get<HolidayItem[]>("/settings/holidays", {
      params: {
        year: params?.year || undefined,
        includeArchived: params?.includeArchived ?? false,
        type: params?.type || undefined,
        search: params?.search?.trim() || undefined,
      },
    });
    return res.data;
  },

  async createHoliday(payload: HolidayPayload) {
    const res = await apiClient.post<HolidayItem>("/settings/holidays", payload);
    return res.data;
  },

  async updateHoliday(id: string, payload: HolidayPayload) {
    const res = await apiClient.put<HolidayItem>(`/settings/holidays/${id}`, payload);
    return res.data;
  },

  async archiveHoliday(id: string) {
    const res = await apiClient.patch<HolidayItem>(`/settings/holidays/${id}/archive`);
    return res.data;
  },

  async restoreHoliday(id: string) {
    const res = await apiClient.patch<HolidayItem>(`/settings/holidays/${id}/restore`);
    return res.data;
  },

  async updatePersonalPreferences(payload: {
    themePreference: ThemePreference;
    emailNotificationsEnabled: boolean;
    notifyLeaveEvents: boolean;
    notifyAttendanceEvents: boolean;
    notifyPayrollEvents: boolean;
    notifyRecruitmentEvents: boolean;
    notifyDocumentEvents: boolean;
    notifyHelpdeskEvents: boolean;
  }) {
    const res = await apiClient.put<UserPreferenceItem>("/settings/preferences", payload);
    return res.data;
  },

  async listAdminUsers() {
    const res = await apiClient.get<AdminUserItem[]>("/settings/users");
    return res.data;
  },

  async updateUserStatus(id: string, status: AccountStatus, reason?: string) {
    const res = await apiClient.patch<AdminUserItem>(`/settings/users/${id}/status`, {
      status,
      reason,
    });
    return res.data;
  },

  async updateUserRole(id: string, role: UserRole, reason?: string) {
    const res = await apiClient.patch<AdminUserItem>(`/settings/users/${id}/role`, {
      role,
      reason,
    });
    return res.data;
  },

  async initiatePasswordReset(id: string) {
    const res = await apiClient.post<{
      userId: string;
      email: string;
      expiresAt: string;
      message: string;
    }>(`/settings/users/${id}/reset-password`);
    return res.data;
  },

  async listAuditLogs(params: { section?: string; page: number; size: number }) {
    const res = await apiClient.get<PageResult<SettingsAuditLogItem>>("/settings/audit", {
      params: {
        section: params.section || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },
};
