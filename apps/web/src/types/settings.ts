export type HolidayType = "NATIONAL" | "REGIONAL" | "COMPANY_OBSERVED" | "OPTIONAL";
export type ThemePreference = "SYSTEM" | "LIGHT" | "DARK";
export type UserRole = "SUPER_ADMIN" | "HR_ADMIN" | "SENIOR_MANAGER" | "EMPLOYEE";
export type AccountStatus = "ACTIVE" | "INACTIVE" | "SUSPENDED";

export interface CompanyProfileSetting {
  companyName: string;
  logoUrl: string | null;
  contactEmail: string | null;
  contactPhone: string | null;
  website: string | null;
  address: string | null;
  timezone: string;
  currencyCode: string;
  dateFormat: string;
  financialYearStartMonth: number;
  excludeHolidaysFromLeave: boolean;
  updatedAt: string;
}

export interface HolidayItem {
  id: string;
  name: string;
  holidayDate: string;
  holidayType: HolidayType;
  description: string | null;
  optionalHoliday: boolean;
  active: boolean;
  archived: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface HolidayPayload {
  name: string;
  holidayDate: string;
  holidayType: HolidayType;
  description?: string;
  optionalHoliday: boolean;
  active: boolean;
}

export interface UserPreferenceItem {
  userId: string;
  themePreference: ThemePreference;
  emailNotificationsEnabled: boolean;
  notifyLeaveEvents: boolean;
  notifyAttendanceEvents: boolean;
  notifyPayrollEvents: boolean;
  notifyRecruitmentEvents: boolean;
  notifyDocumentEvents: boolean;
  notifyHelpdeskEvents: boolean;
  updatedAt: string;
}

export interface AdminUserItem {
  id: string;
  firstName: string;
  lastName: string;
  email: string;
  phone: string;
  role: UserRole;
  department: string;
  designation: string;
  employeeId: string;
  status: AccountStatus;
  profilePicture: string | null;
  createdDate: string;
  updatedDate: string;
}

export interface PolicySummaryItem {
  moduleKey: string;
  title: string;
  summary: string;
  routePath: string;
  canEdit: boolean;
}

export interface SettingsAuditLogItem {
  id: string;
  section: string;
  action: string;
  targetEntity: string;
  targetIdentifier: string | null;
  previousSummary: string | null;
  newSummary: string | null;
  performedByUserId: string | null;
  performedByName: string | null;
  performedAt: string;
}

export interface SettingsWorkspace {
  viewerRole: UserRole;
  canManageCompanyAndGeneral: boolean;
  canManageRoles: boolean;
  canManageHolidaysAndUsers: boolean;
  canViewAudit: boolean;
  organization: CompanyProfileSetting;
  personalPreferences: UserPreferenceItem;
  modulePolicies: PolicySummaryItem[];
}
