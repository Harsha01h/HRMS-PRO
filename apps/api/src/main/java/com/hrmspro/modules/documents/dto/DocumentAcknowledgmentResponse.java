package com.hrmspro.modules.documents.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentAcknowledgmentResponse(
    UUID id,
    UUID documentId,
    int versionNumber,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String departmentName,
    OffsetDateTime acknowledgedAt
) {
}
