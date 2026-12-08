import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type {
  CategoryType,
  DocumentCategoryPayload,
  DocumentRequestStatus,
  DocumentStatus,
  DocumentVisibility,
} from "@/types/documents";
import { documentsApi } from "../api/documents-api";

export function useDocumentSummaryQuery() {
  return useQuery({
    queryKey: ["documents", "summary"],
    queryFn: () => documentsApi.getSummary(),
  });
}

export function useDocumentCategoriesQuery(type?: CategoryType, activeOnly = false) {
  return useQuery({
    queryKey: ["document-categories", type ?? "ALL", activeOnly],
    queryFn: () => documentsApi.listCategories(type, activeOnly),
  });
}

export function useDocumentsQuery(
  params: {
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
  },
  enabled = true,
) {
  return useQuery({
    queryKey: ["documents", "list", params],
    queryFn: () => documentsApi.listDocuments(params),
    enabled,
  });
}

export function useMyDocumentsQuery(enabled = true) {
  return useQuery({
    queryKey: ["documents", "my"],
    queryFn: () => documentsApi.listMyDocuments(),
    enabled,
  });
}

export function useEmployeeDocumentsOverviewQuery(employeeId: string | null, enabled = true) {
  return useQuery({
    queryKey: ["documents", "employee", employeeId],
    queryFn: () => documentsApi.getEmployeeOverview(employeeId!),
    enabled: Boolean(employeeId) && enabled,
  });
}

export function useCompanyLibraryQuery(params?: { categoryId?: string; search?: string; includeAll?: boolean }) {
  return useQuery({
    queryKey: ["documents", "company", params],
    queryFn: () => documentsApi.listCompanyLibrary(params),
  });
}

export function useDocumentDetailQuery(documentId: string | null) {
  return useQuery({
    queryKey: ["documents", "detail", documentId],
    queryFn: () => documentsApi.getDocumentDetail(documentId!),
    enabled: Boolean(documentId),
  });
}

export function useDocumentRequestsQuery(
  params: {
    employeeId?: string;
    status?: DocumentRequestStatus;
    overdueOnly?: boolean;
    page: number;
    size: number;
  },
  enabled = true,
) {
  return useQuery({
    queryKey: ["document-requests", "list", params],
    queryFn: () => documentsApi.listRequests(params),
    enabled,
  });
}

export function useMyDocumentRequestsQuery(enabled = true) {
  return useQuery({
    queryKey: ["document-requests", "my"],
    queryFn: () => documentsApi.listMyRequests(),
    enabled,
  });
}

export function useExpiryReportQuery(daysWindow = 60, enabled = true) {
  return useQuery({
    queryKey: ["documents", "reports", "expiry", daysWindow],
    queryFn: () => documentsApi.getExpiryReport(daysWindow),
    enabled,
  });
}

export function useComplianceReportQuery(enabled = true) {
  return useQuery({
    queryKey: ["documents", "reports", "compliance"],
    queryFn: () => documentsApi.getComplianceReport(),
    enabled,
  });
}

export function useAcknowledgmentReportQuery(enabled = true) {
  return useQuery({
    queryKey: ["documents", "reports", "acknowledgments"],
    queryFn: () => documentsApi.getAcknowledgmentReport(),
    enabled,
  });
}

function useInvalidateDocuments() {
  const qc = useQueryClient();
  return () => {
    qc.invalidateQueries({ queryKey: ["documents"] });
    qc.invalidateQueries({ queryKey: ["document-categories"] });
    qc.invalidateQueries({ queryKey: ["document-requests"] });
    qc.invalidateQueries({ queryKey: ["dashboard"] });
  };
}

export function useCreateCategoryMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: (payload: DocumentCategoryPayload) => documentsApi.createCategory(payload),
    onSuccess: invalidate,
  });
}

export function useUpdateCategoryMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: DocumentCategoryPayload }) =>
      documentsApi.updateCategory(id, payload),
    onSuccess: invalidate,
  });
}

export function useUploadDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({
      payload,
      onProgress,
    }: {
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
      };
      onProgress?: (pct: number) => void;
    }) => documentsApi.uploadDocument(payload, onProgress),
    onSuccess: invalidate,
  });
}

export function useUploadMyDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({
      payload,
      onProgress,
    }: {
      payload: {
        categoryId: string;
        title: string;
        description?: string;
        issueDate?: string;
        expiryDate?: string;
        file: File;
      };
      onProgress?: (pct: number) => void;
    }) => documentsApi.uploadMyDocument(payload, onProgress),
    onSuccess: invalidate,
  });
}

export function useUploadCompanyDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({
      payload,
      onProgress,
    }: {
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
      };
      onProgress?: (pct: number) => void;
    }) => documentsApi.uploadCompanyDocument(payload, onProgress),
    onSuccess: invalidate,
  });
}

export function useAddDocumentVersionMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({
      documentId,
      payload,
      onProgress,
    }: {
      documentId: string;
      payload: {
        changeReason?: string;
        newExpiryDate?: string;
        requireNewAcknowledgment?: boolean;
        file: File;
      };
      onProgress?: (pct: number) => void;
    }) => documentsApi.addVersion(documentId, payload, onProgress),
    onSuccess: invalidate,
  });
}

export function useVerifyDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason?: string }) => documentsApi.verifyDocument(id, reason),
    onSuccess: invalidate,
  });
}

export function useRejectDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason: string }) => documentsApi.rejectDocument(id, reason),
    onSuccess: invalidate,
  });
}

export function useArchiveDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason?: string }) => documentsApi.archiveDocument(id, reason),
    onSuccess: invalidate,
  });
}

export function useRestoreDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({ id, reason }: { id: string; reason?: string }) => documentsApi.restoreDocument(id, reason),
    onSuccess: invalidate,
  });
}

export function usePublishDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({
      id,
      requireNewAcknowledgment,
      reason,
    }: {
      id: string;
      requireNewAcknowledgment?: boolean;
      reason?: string;
    }) => documentsApi.publishDocument(id, requireNewAcknowledgment, reason),
    onSuccess: invalidate,
  });
}

export function useAcknowledgeDocumentMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: (id: string) => documentsApi.acknowledgeDocument(id),
    onSuccess: invalidate,
  });
}

export function useCreateDocumentRequestMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: (payload: {
      employeeId: string;
      documentCategoryId: string;
      title: string;
      instructions: string;
      dueDate: string;
    }) => documentsApi.createRequest(payload),
    onSuccess: invalidate,
  });
}

export function useSubmitDocumentRequestMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({
      requestId,
      payload,
      onProgress,
    }: {
      requestId: string;
      payload: {
        title?: string;
        description?: string;
        issueDate?: string;
        expiryDate?: string;
        changeReason?: string;
        file: File;
      };
      onProgress?: (pct: number) => void;
    }) => documentsApi.submitRequest(requestId, payload, onProgress),
    onSuccess: invalidate,
  });
}

export function useCancelDocumentRequestMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: ({ requestId, reason }: { requestId: string; reason: string }) =>
      documentsApi.cancelRequest(requestId, reason),
    onSuccess: invalidate,
  });
}

export function useRunExpiryCheckMutation() {
  const invalidate = useInvalidateDocuments();
  return useMutation({
    mutationFn: () => documentsApi.runExpiryCheckNow(),
    onSuccess: invalidate,
  });
}
