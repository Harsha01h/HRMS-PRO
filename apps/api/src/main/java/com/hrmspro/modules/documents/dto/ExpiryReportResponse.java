package com.hrmspro.modules.documents.dto;

import java.util.List;

public record ExpiryReportResponse(
    long expiring7DaysCount,
    long expiring30DaysCount,
    long expiring60DaysCount,
    long expiredCount,
    long overdueRequestsCount,
    List<DocumentResponse> expiringWithinWindow,
    List<DocumentResponse> expiredDocuments,
    List<DocumentRequestResponse> overdueRequests
) {
}
