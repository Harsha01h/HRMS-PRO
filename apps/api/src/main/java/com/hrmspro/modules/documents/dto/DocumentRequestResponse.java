package com.hrmspro.modules.documents.dto;

import com.hrmspro.modules.documents.domain.DocumentRequestStatus;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentRequestResponse(
    UUID id,
    String requestCode,
    UUID employeeId,
    String employeeCode,
    String employeeName,
    String departmentName,
    UUID documentCategoryId,
    String documentCategoryCode,
    String documentCategoryName,
    String title,
    String instructions,
    UUID requestedByUserId,
    String requestedByName,
    OffsetDateTime requestedAt,
    LocalDate dueDate,
    boolean overdue,
    long daysUntilDue,
    UUID submittedDocumentId,
    String submittedDocumentCode,
    String submittedDocumentTitle,
    DocumentRequestStatus status,
    String reviewComment,
    String cancellationReason,
    OffsetDateTime completedAt,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
