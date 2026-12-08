package com.hrmspro.modules.documents.dto;

public record DocumentSummaryResponse(
    long totalAuthorizedDocuments,
    long verifiedDocuments,
    long pendingVerificationDocuments,
    long rejectedDocuments,
    long expiringSoonDocuments,
    long expiredDocuments,
    long archivedDocuments,
    long publishedCompanyDocuments,
    long pendingDocumentRequests,
    long overdueDocumentRequests,
    long pendingPolicyAcknowledgments,
    long missingRequiredEmployeeDocs
) {
}
