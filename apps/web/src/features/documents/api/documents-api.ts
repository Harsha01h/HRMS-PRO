import { apiClient } from "@/lib/api-client";
import type {
  AcknowledgmentReportItem,
  CategoryType,
  ComplianceReport,
  DocumentAcknowledgmentItem,
  DocumentCategoryItem,
  DocumentCategoryPayload,
  DocumentDetail,
  DocumentItem,
  DocumentRequestItem,
  DocumentRequestStatus,
  DocumentStatus,
  DocumentSummary,
  DocumentVersionItem,
  DocumentVisibility,
  EmployeeDocumentsOverview,
  ExpiryReport,
} from "@/types/documents";
import type { PageResult } from "@/types/payroll";

export const documentsApi = {
  async getSummary() {
    const res = await apiClient.get<DocumentSummary>("/documents/summary");
    return res.data;
  },

  async listCategories(type?: CategoryType, activeOnly = false) {
    const res = await apiClient.get<DocumentCategoryItem[]>("/document-categories", {
      params: {
        type: type || undefined,
        activeOnly,
      },
    });
    return res.data;
  },

  async createCategory(payload: DocumentCategoryPayload) {
    const res = await apiClient.post<DocumentCategoryItem>("/document-categories", payload);
    return res.data;
  },

  async updateCategory(id: string, payload: DocumentCategoryPayload) {
    const res = await apiClient.put<DocumentCategoryItem>(`/document-categories/${id}`, payload);
    return res.data;
  },

  async listDocuments(params: {
    employeeId?: string;
    departmentId?: string;
    categoryId?: string;
    categoryType?: CategoryType;
    status?: DocumentStatus;
    expiringWithinDays30?: boolean;
    includeArchived?: boolean;
    search?: string;
    page: number;
    size: number;
  }) {
    const res = await apiClient.get<PageResult<DocumentItem>>("/documents", {
      params: {
        employeeId: params.employeeId || undefined,
        departmentId: params.departmentId || undefined,
        categoryId: params.categoryId || undefined,
        categoryType: params.categoryType || undefined,
        status: params.status || undefined,
        expiringWithinDays30: params.expiringWithinDays30 || undefined,
        includeArchived: params.includeArchived ?? false,
        search: params.search?.trim() || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async listMyDocuments() {
    const res = await apiClient.get<DocumentItem[]>("/documents/my");
    return res.data;
  },

  async getEmployeeOverview(employeeId: string) {
    const res = await apiClient.get<EmployeeDocumentsOverview>(`/documents/employee/${employeeId}`);
    return res.data;
  },

  async listCompanyLibrary(params?: { categoryId?: string; search?: string; includeAll?: boolean }) {
    const res = await apiClient.get<DocumentItem[]>("/documents/company", {
      params: {
        categoryId: params?.categoryId || undefined,
        search: params?.search?.trim() || undefined,
        includeAll: params?.includeAll ?? false,
      },
    });
    return res.data;
  },

  async getDocumentDetail(id: string) {
    const res = await apiClient.get<DocumentDetail>(`/documents/${id}`);
    return res.data;
  },

  async uploadDocument(
    payload: {
      employeeId?: string;
      categoryId: string;
      title: string;
      description?: string;
      issueDate?: string;
      expiryDate?: string;
      visibility?: DocumentVisibility;
      departmentId?: string;
      file: File;
    },
    onProgress?: (pct: number) => void,
  ) {
    const form = new FormData();
    if (payload.employeeId) form.append("employeeId", payload.employeeId);
    form.append("categoryId", payload.categoryId);
    form.append("title", payload.title);
    if (payload.description) form.append("description", payload.description);
    if (payload.issueDate) form.append("issueDate", payload.issueDate);
    if (payload.expiryDate) form.append("expiryDate", payload.expiryDate);
    if (payload.visibility) form.append("visibility", payload.visibility);
    if (payload.departmentId) form.append("departmentId", payload.departmentId);
    form.append("file", payload.file);

    const res = await apiClient.post<DocumentItem>("/documents", form, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (e) => {
        if (onProgress && e.total) {
          onProgress(Math.round((e.loaded * 100) / e.total));
        }
      },
    });
    return res.data;
  },

  async uploadMyDocument(
    payload: {
      categoryId: string;
      title: string;
      description?: string;
      issueDate?: string;
      expiryDate?: string;
      file: File;
    },
    onProgress?: (pct: number) => void,
  ) {
    const form = new FormData();
    form.append("categoryId", payload.categoryId);
    form.append("title", payload.title);
    if (payload.description) form.append("description", payload.description);
    if (payload.issueDate) form.append("issueDate", payload.issueDate);
    if (payload.expiryDate) form.append("expiryDate", payload.expiryDate);
    form.append("file", payload.file);

    const res = await apiClient.post<DocumentItem>("/documents/my/upload", form, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (e) => {
        if (onProgress && e.total) {
          onProgress(Math.round((e.loaded * 100) / e.total));
        }
      },
    });
    return res.data;
  },

  async uploadCompanyDocument(
    payload: {
      categoryId: string;
      title: string;
      description?: string;
      issueDate?: string;
      expiryDate?: string;
      visibility?: DocumentVisibility;
      departmentId?: string;
      requiresAcknowledgment: boolean;
      publishImmediately: boolean;
      file: File;
    },
    onProgress?: (pct: number) => void,
  ) {
    const form = new FormData();
    form.append("categoryId", payload.categoryId);
    form.append("title", payload.title);
    if (payload.description) form.append("description", payload.description);
    if (payload.issueDate) form.append("issueDate", payload.issueDate);
    if (payload.expiryDate) form.append("expiryDate", payload.expiryDate);
    if (payload.visibility) form.append("visibility", payload.visibility);
    if (payload.departmentId) form.append("departmentId", payload.departmentId);
    form.append("requiresAcknowledgment", String(payload.requiresAcknowledgment));
    form.append("publishImmediately", String(payload.publishImmediately));
    form.append("file", payload.file);

    const res = await apiClient.post<DocumentItem>("/documents/company", form, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (e) => {
        if (onProgress && e.total) {
          onProgress(Math.round((e.loaded * 100) / e.total));
        }
      },
    });
    return res.data;
  },

  async addVersion(
    documentId: string,
    payload: {
      changeReason?: string;
      newExpiryDate?: string;
      requireNewAcknowledgment?: boolean;
      file: File;
    },
    onProgress?: (pct: number) => void,
  ) {
    const form = new FormData();
    if (payload.changeReason) form.append("changeReason", payload.changeReason);
    if (payload.newExpiryDate) form.append("newExpiryDate", payload.newExpiryDate);
    if (payload.requireNewAcknowledgment) {
      form.append("requireNewAcknowledgment", "true");
    }
    form.append("file", payload.file);

    const res = await apiClient.post<DocumentVersionItem>(`/documents/${documentId}/versions`, form, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (e) => {
        if (onProgress && e.total) {
          onProgress(Math.round((e.loaded * 100) / e.total));
        }
      },
    });
    return res.data;
  },

  async verifyDocument(id: string, reason?: string) {
    const res = await apiClient.post<DocumentItem>(`/documents/${id}/verify`, { reason });
    return res.data;
  },

  async rejectDocument(id: string, reason: string) {
    const res = await apiClient.post<DocumentItem>(`/documents/${id}/reject`, { reason });
    return res.data;
  },

  async archiveDocument(id: string, reason?: string) {
    const res = await apiClient.post<DocumentItem>(`/documents/${id}/archive`, { reason });
    return res.data;
  },

  async restoreDocument(id: string, reason?: string) {
    const res = await apiClient.post<DocumentItem>(`/documents/${id}/restore`, { reason });
    return res.data;
  },

  async publishDocument(id: string, requireNewAcknowledgment = false, reason?: string) {
    const res = await apiClient.post<DocumentItem>(`/documents/${id}/publish`, {
      reason,
      requireNewAcknowledgment,
    });
    return res.data;
  },

  async acknowledgeDocument(id: string) {
    const res = await apiClient.post<DocumentAcknowledgmentItem>(`/documents/${id}/acknowledge`);
    return res.data;
  },

  async fetchBlob(documentId: string, versionId?: string, inline = false) {
    const url = versionId
      ? `/documents/${documentId}/versions/${versionId}/download`
      : `/documents/${documentId}/download`;
    const res = await apiClient.get<Blob>(url, {
      params: { inline },
      responseType: "blob",
    });
    return res.data;
  },

  async fetchExternalBlob(downloadEndpoint: string) {
    const res = await apiClient.get<Blob>(downloadEndpoint, {
      responseType: "blob",
    });
    return res.data;
  },

  async listRequests(params: {
    employeeId?: string;
    status?: DocumentRequestStatus;
    overdueOnly?: boolean;
    page: number;
    size: number;
  }) {
    const res = await apiClient.get<PageResult<DocumentRequestItem>>("/document-requests", {
      params: {
        employeeId: params.employeeId || undefined,
        status: params.status || undefined,
        overdueOnly: params.overdueOnly || undefined,
        page: params.page,
        size: params.size,
      },
    });
    return res.data;
  },

  async listMyRequests() {
    const res = await apiClient.get<DocumentRequestItem[]>("/document-requests/my");
    return res.data;
  },

  async createRequest(payload: {
    employeeId: string;
    documentCategoryId: string;
    title: string;
    instructions: string;
    dueDate: string;
  }) {
    const res = await apiClient.post<DocumentRequestItem>("/document-requests", payload);
    return res.data;
  },

  async submitRequest(
    requestId: string,
    payload: {
      title?: string;
      description?: string;
      issueDate?: string;
      expiryDate?: string;
      changeReason?: string;
      file: File;
    },
    onProgress?: (pct: number) => void,
  ) {
    const form = new FormData();
    if (payload.title) form.append("title", payload.title);
    if (payload.description) form.append("description", payload.description);
    if (payload.issueDate) form.append("issueDate", payload.issueDate);
    if (payload.expiryDate) form.append("expiryDate", payload.expiryDate);
    if (payload.changeReason) form.append("changeReason", payload.changeReason);
    form.append("file", payload.file);

    const res = await apiClient.post<DocumentRequestItem>(`/document-requests/${requestId}/submit`, form, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (e) => {
        if (onProgress && e.total) {
          onProgress(Math.round((e.loaded * 100) / e.total));
        }
      },
    });
    return res.data;
  },

  async cancelRequest(requestId: string, reason: string) {
    const res = await apiClient.post<DocumentRequestItem>(`/document-requests/${requestId}/cancel`, { reason });
    return res.data;
  },

  async getExpiryReport(daysWindow = 60) {
    const res = await apiClient.get<ExpiryReport>("/documents/reports/expiry", {
      params: { daysWindow },
    });
    return res.data;
  },

  async getComplianceReport() {
    const res = await apiClient.get<ComplianceReport>("/documents/reports/compliance");
    return res.data;
  },

  async exportComplianceCsv() {
    const res = await apiClient.get<Blob>("/documents/reports/compliance/export-csv", {
      responseType: "blob",
    });
    return res.data;
  },

  async getAcknowledgmentReport() {
    const res = await apiClient.get<AcknowledgmentReportItem[]>("/documents/reports/acknowledgments");
    return res.data;
  },

  async runExpiryCheckNow() {
    const res = await apiClient.post<{
      markedExpiredCount: number;
      expiryRemindersDispatched: number;
      requestRemindersDispatched: number;
    }>("/documents/reports/run-expiry-check");
    return res.data;
  },
};
