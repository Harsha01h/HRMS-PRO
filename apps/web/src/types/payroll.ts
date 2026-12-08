export type ComponentType = "EARNING" | "DEDUCTION" | "EMPLOYER_CONTRIBUTION";
export type CalculationType = "FIXED" | "PERCENTAGE";
export type CalculationBase = "NONE" | "MONTHLY_GROSS" | "BASIC";
export type ProrationBasis = "CALENDAR_DAYS" | "WORKING_DAYS";
export type PayrollRunStatus =
  | "DRAFT"
  | "PROCESSING"
  | "CALCULATED"
  | "APPROVED"
  | "FINALIZED"
  | "CANCELLED"
  | "FAILED";
export type PayrollRecordStatus = "CALCULATED" | "FLAGGED" | "LOCKED";
export type PayslipStatus = "GENERATED" | "PUBLISHED";

export interface PayrollPolicy {
  id: string;
  code: string;
  currencyCode: string;
  prorationBasis: ProrationBasis;
  treatMissingAttendanceAsAbsent: boolean;
  autoPublishPayslipsOnFinalize: boolean;
  enableLateDeduction: boolean;
  lateThresholdDays: number;
  latePenaltyFractionPerUnit: number;
  enableOvertimePay: boolean;
  overtimeMultiplier: number;
  companyDisplayName: string;
  updatedAt: string;
}

export interface UpdatePayrollPolicyPayload {
  currencyCode: string;
  prorationBasis: ProrationBasis;
  treatMissingAttendanceAsAbsent: boolean;
  autoPublishPayslipsOnFinalize: boolean;
  enableLateDeduction: boolean;
  lateThresholdDays: number;
  latePenaltyFractionPerUnit: number;
  enableOvertimePay: boolean;
  overtimeMultiplier: number;
  companyDisplayName: string;
}

export interface SalaryComponentItem {
  id: string;
  code: string;
  name: string;
  componentType: ComponentType;
  calculationType: CalculationType;
  calculationBase: CalculationBase;
  defaultValue: number;
  proratable: boolean;
  taxable: boolean;
  statutory: boolean;
  active: boolean;
  displayOrder: number;
  description: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface SalaryComponentPayload {
  code: string;
  name: string;
  componentType: ComponentType;
  calculationType: CalculationType;
  calculationBase: CalculationBase;
  defaultValue: number;
  proratable: boolean;
  taxable: boolean;
  statutory: boolean;
  active: boolean;
  displayOrder: number;
  description?: string;
}

export interface SalaryStructureComponentItem {
  id: string;
  componentId: string;
  componentCode: string;
  componentName: string;
  componentType: ComponentType;
  effectiveCalculationType: CalculationType;
  effectiveCalculationBase: CalculationBase;
  amountOrPercentage: number;
  proratable: boolean;
  displayOrder: number;
}

export interface SalaryStructureItem {
  id: string;
  code: string;
  name: string;
  description: string | null;
  active: boolean;
  createdByEmail: string | null;
  components: SalaryStructureComponentItem[];
  createdAt: string;
  updatedAt: string;
}

export interface SalaryStructurePayload {
  code: string;
  name: string;
  description?: string;
  active: boolean;
  components: Array<{
    componentId: string;
    overrideCalculationType?: CalculationType | null;
    overrideCalculationBase?: CalculationBase | null;
    amountOrPercentage: number;
    proratable: boolean;
    displayOrder: number;
  }>;
}

export interface StructurePreview {
  structureId: string;
  structureCode: string;
  structureName: string;
  monthlyGross: number;
  totalEarnings: number;
  totalDeductions: number;
  totalEmployerContributions: number;
  estimatedNetPay: number;
  lines: Array<{
    componentCode: string;
    componentName: string;
    componentType: ComponentType;
    calculationType: CalculationType;
    calculationBase: CalculationBase;
    configuredValue: number;
    monthlyAmount: number;
  }>;
}

export interface EmployeeSalaryItem {
  id: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  designation: string;
  salaryStructureId: string;
  salaryStructureCode: string;
  salaryStructureName: string;
  monthlyGross: number;
  effectiveFrom: string;
  effectiveTo: string | null;
  currencyCode: string;
  revisionReason: string | null;
  createdByEmail: string | null;
  activeCurrently: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface EmployeeCompensationOverview {
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  designation: string;
  currentSalary: EmployeeSalaryItem | null;
  revisionHistory: EmployeeSalaryItem[];
}

export interface AssignEmployeeSalaryPayload {
  salaryStructureId: string;
  monthlyGross: number;
  effectiveFrom: string;
  effectiveTo?: string | null;
  currencyCode?: string;
  revisionReason?: string;
}

export interface PayrollRunItem {
  id: string;
  payrollMonth: number;
  payrollYear: number;
  periodStart: string;
  periodEnd: string;
  totalCalendarDays: number;
  totalWorkingDays: number;
  prorationBasis: ProrationBasis;
  currencyCode: string;
  status: PayrollRunStatus;
  totalEmployees: number;
  flaggedEmployees: number;
  totalGrossEarnings: number;
  totalDeductions: number;
  totalEmployerContributions: number;
  totalNetPay: number;
  notes: string | null;
  failureReason: string | null;
  initiatedByEmail: string | null;
  approvedByEmail: string | null;
  approvedAt: string | null;
  finalizedByEmail: string | null;
  finalizedAt: string | null;
  publishedPayslipsCount: number;
  createdAt: string;
  updatedAt: string;
}

export interface PayrollRecordItem {
  id: string;
  payrollRunId: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  designation: string;
  salaryStructureName: string;
  currencyCode: string;
  monthlyGrossConfigured: number;
  periodStart: string;
  periodEnd: string;
  scheduledWorkingDays: number;
  attendedDays: number;
  paidLeaveDays: number;
  unpaidLeaveDays: number;
  absentDays: number;
  lopDays: number;
  payableDays: number;
  totalDaysInBasis: number;
  proratedGross: number;
  totalEarnings: number;
  totalDeductions: number;
  lopDeductionAmount: number;
  manualEarningsAdjustment: number;
  manualDeductionsAdjustment: number;
  employerContributions: number;
  netPay: number;
  status: PayrollRecordStatus;
  warningMessage: string | null;
  locked: boolean;
  calculatedAt: string;
}

export interface PayrollRecordDetail extends PayrollRecordItem {
  payrollMonth: number;
  payrollYear: number;
  calculationNotes: string | null;
  componentLines: Array<{
    id: string;
    salaryComponentId: string | null;
    componentCode: string;
    componentName: string;
    componentType: ComponentType;
    calculationType: CalculationType;
    calculationBase: CalculationBase;
    configuredValue: number;
    baseMonthlyAmount: number;
    calculatedAmount: number;
    prorated: boolean;
    displayOrder: number;
  }>;
  adjustments: Array<{
    id: string;
    adjustmentType: ComponentType;
    label: string;
    amount: number;
    reason: string;
    createdByEmail: string | null;
    createdAt: string;
  }>;
}

export interface PayslipItem {
  id: string;
  payrollRecordId: string;
  payrollRunId: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  designation: string;
  payslipNumber: string;
  payrollMonth: number;
  payrollYear: number;
  currencyCode: string;
  status: PayslipStatus;
  grossEarnings: number;
  totalDeductions: number;
  employerContributions: number;
  netPay: number;
  generatedAt: string;
  publishedAt: string | null;
}

export interface PayslipDetail {
  id: string;
  payrollRunId: string;
  payrollRecordId: string;
  companyDisplayName: string;
  payslipNumber: string;
  payrollMonth: number;
  payrollYear: number;
  periodStart: string;
  periodEnd: string;
  currencyCode: string;
  status: PayslipStatus;
  generatedAt: string;
  publishedAt: string | null;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  designation: string;
  salaryStructureName: string;
  monthlyGrossConfigured: number;
  scheduledWorkingDays: number;
  attendedDays: number;
  paidLeaveDays: number;
  unpaidLeaveDays: number;
  absentDays: number;
  lopDays: number;
  payableDays: number;
  totalDaysInBasis: number;
  grossEarnings: number;
  totalDeductions: number;
  lopDeductionAmount: number;
  employerContributions: number;
  netPay: number;
  calculationNotes: string | null;
  earnings: Array<{
    componentCode: string;
    componentName: string;
    configuredValue: number;
    calculatedAmount: number;
    prorated: boolean;
  }>;
  deductions: Array<{
    componentCode: string;
    componentName: string;
    configuredValue: number;
    calculatedAmount: number;
    prorated: boolean;
  }>;
  employerContributionLines: Array<{
    componentCode: string;
    componentName: string;
    configuredValue: number;
    calculatedAmount: number;
    prorated: boolean;
  }>;
  adjustments: Array<{
    adjustmentType: string;
    label: string;
    amount: number;
    reason: string;
  }>;
  statutoryDisclaimer: string;
}

export interface PayrollSummaryReport {
  payrollRunId: string;
  payrollMonth: number;
  payrollYear: number;
  status: PayrollRunStatus;
  currencyCode: string;
  totalEmployees: number;
  flaggedEmployees: number;
  totalGrossEarnings: number;
  totalDeductions: number;
  totalEmployerContributions: number;
  totalNetPay: number;
  averageNetPay: number;
  totalLopDays: number;
  totalPaidLeaveDays: number;
  totalUnpaidLeaveDays: number;
}

export interface DepartmentPayrollReport {
  departmentName: string;
  employeeCount: number;
  totalGrossEarnings: number;
  totalDeductions: number;
  totalEmployerContributions: number;
  totalNetPay: number;
}

export interface MonthlyPayrollReport {
  payrollRunId: string;
  payrollMonth: number;
  payrollYear: number;
  status: PayrollRunStatus;
  currencyCode: string;
  totalEmployees: number;
  flaggedEmployees: number;
  totalGrossEarnings: number;
  totalDeductions: number;
  totalEmployerContributions: number;
  totalNetPay: number;
  finalizedAt: string | null;
}

export interface PageResult<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
