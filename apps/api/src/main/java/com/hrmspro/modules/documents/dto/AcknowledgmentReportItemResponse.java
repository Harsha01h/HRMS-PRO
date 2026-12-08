package com.hrmspro.modules.documents.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AcknowledgmentReportItemResponse(
    UUID documentId,
    String documentCode,
    String title,
    String categoryName,
    int currentVersion,
    int requiredVersion,
    OffsetDateTime publishedAt,
    long targetEmployeeCount,
    long acknowledgedCount,
    long pendingCount,
    double completionPercentage
) {
}
