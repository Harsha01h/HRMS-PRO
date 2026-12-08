package com.hrmspro.modules.documents.dto;

import java.util.List;
import java.util.UUID;

public record EmployeeDocumentsOverviewResponse(
    UUID employeeId,
    String employeeCode,
    String employeeName,
    int verifiedCount,
    int pendingCount,
    int rejectedCount,
    int expiringSoonCount,
    int pendingRequestsCount,
    List<String> missingRequiredCategories,
    List<DocumentResponse> documents,
    List<LinkedExternalDocumentItem> recruitmentDocuments,
    List<LinkedExternalDocumentItem> payrollDocuments
) {
    public record LinkedExternalDocumentItem(
        String sourceModule,
        UUID referenceId,
        String code,
        String title,
        String categoryLabel,
        String status,
        String dateLabel,
        String downloadEndpoint
    ) {
    }
}
