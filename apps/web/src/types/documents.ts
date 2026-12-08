export type CategoryType = "EMPLOYEE" | "COMPANY" | "RECRUITMENT" | "PAYROLL";

export type DocumentStatus =
  | "DRAFT"
  | "PENDING_VERIFICATION"
  | "VERIFIED"
  | "REJECTED"
  | "EXPIRED"
  | "ARCHIVED";

export type DocumentVisibility =
  | "PRIVATE"
  | "OWNER_AND_AUTHORIZED_HR"
  | "AUTHORIZED_DEPARTMENT"
  | "COMPANY_WIDE";

export type DocumentRequestStatus =
  | "PENDING"
  | "SUBMITTED"
  | "UNDER_REVIEW"
  | "COMPLETED"
  | "REJECTED"
  | "CANCELLED";

export interface DocumentCategoryItem {
  id: string;
  name: string;
  code: string;
  description: string | null;
  categoryType: CategoryType;
  required: boolean;
  requiresVerification: boolean;
  requiresExpiryDate: boolean;
  allowedFileTypes: string;
  maximumFileSize: number;
  active: boolean;
  sensitive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface DocumentCategoryPayload {
  name: string;
  code: string;
  description?: string;
  categoryType: CategoryType;
  required: boolean;
  requiresVerification: boolean;
  requiresExpiryDate: boolean;
  allowedFileTypes: string;
  maximumFileSize: number;
  active: boolean;
  sensitive: boolean;
}

export interface DocumentItem {
  id: string;
  documentCode: string;
  title: string;
  description: string | null;
  categoryId: string;
  categoryCode: string;
  categoryName: string;
  categoryType: CategoryType;
  categorySensitive: boolean;
  categoryRequiresVerification: boolean;
  ownerEmployeeId: string | null;
  ownerEmployeeCode: string | null;
  ownerEmployeeName: string | null;
  ownerDepartmentName: string | null;
  departmentId: string | null;
  departmentName: string | null;
  uploadedByUserId: string;
  uploadedByName: string | null;
  currentVersion: number;
  currentFileName: string | null;
  currentContentType: string | null;
  currentFileSize: number | null;
  visibility: DocumentVisibility;
  status: DocumentStatus;
  lastVerificationStatus: DocumentStatus | null;
  expired: boolean;
  daysUntilExpiry: number | null;
  issueDate: string | null;
  expiryDate: string | null;
  verifiedByUserId: string | null;
  verifiedByName: string | null;
  verifiedAt: string | null;
  verifiedVersionNumber: number | null;
  rejectionReason: string | null;
  published: boolean;
  publishedAt: string | null;
  requiresAcknowledgment: boolean;
  acknowledgmentVersionRequired: number | null;
  acknowledgedByCurrentUser: boolean;
  acknowledgmentCount: number;
  legalHold: boolean;
  sourceModule: string | null;
  sourceReferenceId: string | null;
  createdAt: string;
  updatedAt: string;
  archivedAt: string | null;
}

export interface DocumentVersionItem {
  id: string;
  versionNumber: number;
  originalFileName: string;
  contentType: string;
  fileSize: number;
  checksum: string;
  scanNote: string;
  uploadedByUserId: string | null;
  uploadedByName: string | null;
  uploadDate: string;
  changeReason: string | null;
}

export interface DocumentAuditLogItem {
  id: string;
  action: string;
  performedByUserId: string | null;
  performedByName: string | null;
  performedAt: string;
  reason: string | null;
  relevantMetadata: string | null;
}

export interface DocumentAcknowledgmentItem {
  id: string;
  documentId: string;
  versionNumber: number;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  acknowledgedAt: string;
}

export interface DocumentDetail {
  document: DocumentItem;
  versions: DocumentVersionItem[];
  auditLogs: DocumentAuditLogItem[];
  acknowledgments: DocumentAcknowledgmentItem[];
}

export interface DocumentRequestItem {
  id: string;
  requestCode: string;
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  departmentName: string;
  documentCategoryId: string;
  documentCategoryCode: string;
  documentCategoryName: string;
  title: string;
  instructions: string;
  requestedByUserId: string | null;
  requestedByName: string | null;
  requestedAt: string;
  dueDate: string;
  overdue: boolean;
  daysUntilDue: number;
  submittedDocumentId: string | null;
  submittedDocumentCode: string | null;
  submittedDocumentTitle: string | null;
  status: DocumentRequestStatus;
  reviewComment: string | null;
  cancellationReason: string | null;
  completedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface DocumentSummary {
  totalAuthorizedDocuments: number;
  verifiedDocuments: number;
  pendingVerificationDocuments: number;
  rejectedDocuments: number;
  expiringSoonDocuments: number;
  expiredDocuments: number;
  archivedDocuments: number;
  publishedCompanyDocuments: number;
  pendingDocumentRequests: number;
  overdueDocumentRequests: number;
  pendingPolicyAcknowledgments: number;
  missingRequiredEmployeeDocs: number;
}

export interface ExpiryReport {
  expiring7DaysCount: number;
  expiring30DaysCount: number;
  expiring60DaysCount: number;
  expiredCount: number;
  overdueRequestsCount: number;
  expiringWithinWindow: DocumentItem[];
  expiredDocuments: DocumentItem[];
  overdueRequests: DocumentRequestItem[];
}

export interface ComplianceReport {
  disclaimer: string;
  requiredCategoryCount: number;
  totalEvaluatedEmployees: number;
  fullyCoveredEmployees: number;
  overallCompletenessPercentage: number;
  categoryCoverage: Array<{
    categoryId: string;
    categoryCode: string;
    categoryName: string;
    verifiedCount: number;
    pendingCount: number;
    missingCount: number;
    coveragePercentage: number;
  }>;
  departmentCompliance: Array<{
    departmentCode: string;
    departmentName: string;
    employeeCount: number;
    fullyCoveredEmployees: number;
    completenessPercentage: number;
  }>;
  employeeCompliance: Array<{
    employeeId: string;
    employeeCode: string;
    employeeName: string;
    departmentName: string;
    requiredCategoriesTotal: number;
    verifiedCategoriesCount: number;
    completenessPercentage: number;
    missingCategories: string[];
  }>;
  pendingVerificationItems: DocumentItem[];
  rejectedItems: DocumentItem[];
}

export interface AcknowledgmentReportItem {
  documentId: string;
  documentCode: string;
  title: string;
  categoryName: string;
  currentVersion: number;
  requiredVersion: number;
  publishedAt: string | null;
  targetEmployeeCount: number;
  acknowledgedCount: number;
  pendingCount: number;
  completionPercentage: number;
}

export interface EmployeeDocumentsOverview {
  employeeId: string;
  employeeCode: string;
  employeeName: string;
  verifiedCount: number;
  pendingCount: number;
  rejectedCount: number;
  expiringSoonCount: number;
  pendingRequestsCount: number;
  missingRequiredCategories: string[];
  documents: DocumentItem[];
  recruitmentDocuments: Array<{
    sourceModule: string;
    referenceId: string;
    code: string;
    title: string;
    categoryLabel: string;
    status: string;
    dateLabel: string;
    downloadEndpoint: string;
  }>;
  payrollDocuments: Array<{
    sourceModule: string;
    referenceId: string;
    code: string;
    title: string;
    categoryLabel: string;
    status: string;
    dateLabel: string;
    downloadEndpoint: string;
  }>;
}
