export type ReportGranularity = "MONTHLY" | "YEARLY";

export type ReportScopeMode =
  | "ORGANIZATION"
  | "HR_ORGANIZATION"
  | "REPORTING_TEAM"
  | "PERSONAL";

export type ExecutiveReportType =
  | "OVERVIEW"
  | "WORKFORCE"
  | "DEPARTMENTS"
  | "ATTENDANCE"
  | "LEAVE"
  | "PAYROLL"
  | "RECRUITMENT"
  | "DOCUMENTS"
  | "HELPDESK";

export interface ReportFilterParams {
  startDate?: string;
  endDate?: string;
  granularity: ReportGranularity;
  departmentId?: string;
  employeeId?: string;
}

export interface LabelCountItem {
  label: string;
  count: number;
  percentage: number;
}

export interface PeriodDelta {
  previousStartDate: string;
  previousEndDate: string;
  currentValue: number;
  previousValue: number;
  absoluteDelta: number;
  percentageChange: number | null;
}

export interface MoneyDelta {
  previousStartDate: string;
  previousEndDate: string;
  currentValue: number;
  previousValue: number;
  absoluteDelta: number;
  percentageChange: number | null;
}

export interface ReportAccessMetadata {
  scopeMode: ReportScopeMode;
  scopeLabel: string;
  allowedReports: ExecutiveReportType[];
  departments: Array<{ id: string; code: string; name: string }>;
  employees: Array<{ id: string; employeeCode: string; fullName: string; departmentId: string | null }>;
  defaultStartDate: string;
  defaultEndDate: string;
  canFilterEmployee: boolean;
  canFilterDepartment: boolean;
}

export interface ExecutiveOverview {
  scopeMode: ReportScopeMode;
  scopeLabel: string;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  allowedReports: ExecutiveReportType[];
  activeHeadcount: number | null;
  attritionRatePercentage: number | null;
  activeDepartmentsCount: number | null;
  attendanceRatePercentage: number;
  averageWorkingHoursPerShift: number;
  approvedLeaveDays: number;
  leaveUtilizationPercentage: number;
  currencyCode: string | null;
  totalGrossEarnings: number | null;
  totalNetPay: number | null;
  vacancyFulfillmentPercentage: number | null;
  offerAcceptancePercentage: number | null;
  documentCompletenessPercentage: number | null;
  expiringDocumentsCount: number | null;
  helpdeskSlaCompliancePercentage: number;
  helpdeskAverageCsat: number | null;
  attendanceComparison: PeriodDelta | null;
  approvedLeaveComparison: PeriodDelta | null;
  netPayrollComparison: MoneyDelta | null;
  helpdeskVolumeComparison: PeriodDelta | null;
  metricDefinitions: Record<string, string>;
}

export interface WorkforceReport {
  scopeMode: ReportScopeMode;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  totalHeadcount: number;
  activeCount: number;
  inactiveCount: number;
  onLeaveCount: number;
  terminatedCount: number;
  joinedInPeriod: number;
  exitedInPeriod: number;
  attritionRatePercentage: number;
  averageHeadcountDenominator: number;
  metricDefinition: string;
  byStatus: LabelCountItem[];
  byEmploymentType: LabelCountItem[];
  trend: Array<{ period: string; joinedCount: number; exitedCount: number; cumulativeHeadcount: number }>;
  departmentBreakdown: Array<{
    departmentId: string | null;
    departmentCode: string;
    departmentName: string;
    totalCount: number;
    activeCount: number;
    onLeaveCount: number;
    inactiveCount: number;
    terminatedCount: number;
  }>;
  joiningComparison: PeriodDelta;
}

export interface DepartmentReport {
  scopeMode: ReportScopeMode;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  totalDepartments: number;
  activeDepartments: number;
  inactiveDepartments: number;
  totalEmployeesInScope: number;
  metricDefinition: string;
  departments: Array<{
    departmentId: string;
    departmentCode: string;
    departmentName: string;
    status: string;
    headName: string | null;
    totalEmployees: number;
    activeEmployees: number;
    onLeaveEmployees: number;
    inactiveEmployees: number;
    terminatedEmployees: number;
    joinedInPeriod: number;
    headcountSharePercentage: number;
  }>;
  growthTrend: Array<{ period: string; departmentName: string; joinedCount: number }>;
}

export interface AttendanceAnalyticsReport {
  scopeMode: ReportScopeMode;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  totalRecords: number;
  countableDays: number;
  presentCount: number;
  lateCount: number;
  halfDayCount: number;
  absentCount: number;
  onLeaveCount: number;
  totalWorkingHours: number;
  averageWorkingHoursPerShift: number;
  attendanceRatePercentage: number;
  punctualityRatePercentage: number;
  metricDefinition: string;
  statusBreakdown: LabelCountItem[];
  trend: Array<{
    period: string;
    presentCount: number;
    lateCount: number;
    halfDayCount: number;
    absentCount: number;
    onLeaveCount: number;
    workingHours: number;
    attendanceRatePercentage: number;
  }>;
  departmentBreakdown: Array<{
    departmentName: string;
    totalRecords: number;
    countableDays: number;
    presentCount: number;
    lateCount: number;
    halfDayCount: number;
    absentCount: number;
    onLeaveCount: number;
    workingHours: number;
    averageWorkingHoursPerShift: number;
    attendanceRatePercentage: number;
  }>;
  attendanceRateComparison: PeriodDelta;
}

export interface LeaveAnalyticsReport {
  scopeMode: ReportScopeMode;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  balanceYear: number;
  totalRequests: number;
  approvedCount: number;
  rejectedCount: number;
  pendingCount: number;
  cancelledCount: number;
  approvalRatePercentage: number;
  totalApprovedDays: number;
  totalAllocatedDays: number;
  totalUsedDays: number;
  totalRemainingDays: number;
  overallUtilizationPercentage: number;
  metricDefinition: string;
  byLeaveType: Array<{
    leaveTypeCode: string;
    leaveTypeName: string;
    paid: boolean;
    requestCount: number;
    approvedCount: number;
    approvedDays: number;
    balanceAllocatedDays: number;
    balanceUsedDays: number;
    balancePendingDays: number;
    balanceRemainingDays: number;
    utilizationPercentage: number;
  }>;
  byStatus: LabelCountItem[];
  trend: Array<{
    period: string;
    totalRequests: number;
    approvedCount: number;
    rejectedCount: number;
    pendingCount: number;
    approvedDays: number;
  }>;
  approvedDaysComparison: PeriodDelta;
}

export interface PayrollAnalyticsReport {
  scopeMode: ReportScopeMode;
  personalPayslipsOnly: boolean;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  currencyCode: string;
  recordsCount: number;
  totalGrossEarnings: number;
  totalDeductions: number;
  totalEmployerContributions: number;
  totalNetPay: number;
  averageNetPay: number;
  metricDefinition: string;
  periodTrend: Array<{
    period: string;
    runsOrPayslipsCount: number;
    coveredEmployeesCount: number;
    grossEarnings: number;
    totalDeductions: number;
    employerContributions: number;
    netPay: number;
  }>;
  departmentExpenses: Array<{
    departmentName: string;
    employeeRecordsCount: number;
    grossEarnings: number;
    totalDeductions: number;
    employerContributions: number;
    netPay: number;
    netSharePercentage: number;
  }>;
  netPayComparison: MoneyDelta;
}

export interface RecruitmentAnalyticsReport {
  scopeMode: ReportScopeMode;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  openJobsCount: number;
  totalVacancies: number;
  filledVacancies: number;
  vacancyFulfillmentPercentage: number;
  totalApplications: number;
  shortlistedCount: number;
  hiredCount: number;
  decidedOffersCount: number;
  acceptedOffersCount: number;
  offerAcceptancePercentage: number;
  averageTimeToHireDays: number | null;
  timeToHireEvaluatedCount: number;
  metricDefinition: string;
  stageFunnel: LabelCountItem[];
  sourceBreakdown: LabelCountItem[];
  hiringTrend: Array<{ period: string; applicationsCount: number; hiredCount: number }>;
  departmentBreakdown: Array<{
    departmentName: string;
    openJobs: number;
    totalVacancies: number;
    filledVacancies: number;
    applicationsCount: number;
    hiredCount: number;
  }>;
}

export interface DocumentAnalyticsReport {
  scopeMode: ReportScopeMode;
  personalDocumentsOnly: boolean;
  totalDocuments: number;
  verifiedCount: number;
  pendingVerificationCount: number;
  rejectedCount: number;
  expiringWithin30DaysCount: number;
  expiredCount: number;
  archivedCount: number;
  overdueRequestsCount: number;
  mandatoryCategoriesCount: number;
  completenessPercentage: number;
  metricDefinition: string;
  statusBreakdown: LabelCountItem[];
  categoryBreakdown: Array<{
    categoryCode: string;
    categoryName: string;
    categoryType: string;
    required: boolean;
    totalCount: number;
    verifiedCount: number;
    pendingCount: number;
    expiringSoonCount: number;
    expiredCount: number;
  }>;
}

export interface HelpdeskAnalyticsReport {
  scopeMode: ReportScopeMode;
  startDate: string;
  endDate: string;
  granularity: ReportGranularity;
  totalAuthorizedTickets: number;
  openOrActiveTickets: number;
  resolvedOrClosedTickets: number;
  activeOverdueTickets: number;
  reopenedTickets: number;
  firstResponseEvaluatedCount: number;
  firstResponseExcludedMissingCount: number;
  averageFirstResponseMinutes: number;
  firstResponseCompliancePercentage: number;
  resolutionEvaluatedCount: number;
  resolutionExcludedMissingCount: number;
  averageResolutionMinutes: number;
  resolutionCompliancePercentage: number;
  averageSatisfactionRating: number | null;
  feedbackCount: number;
  metricDefinition: string;
  volumeTrend: Array<{ period: string; createdCount: number; resolvedCount: number; breachedCount: number }>;
  categoryBreakdown: Array<{
    categoryCode: string;
    categoryName: string;
    totalCount: number;
    activeCount: number;
    resolvedOrClosedCount: number;
    breachedCount: number;
  }>;
  priorityBreakdown: LabelCountItem[];
  ticketVolumeComparison: PeriodDelta;
}
