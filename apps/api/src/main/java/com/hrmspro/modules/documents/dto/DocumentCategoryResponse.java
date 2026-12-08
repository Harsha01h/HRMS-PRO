package com.hrmspro.modules.documents.dto;

import com.hrmspro.modules.documents.domain.CategoryType;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DocumentCategoryResponse(
    UUID id,
    String name,
    String code,
    String description,
    CategoryType categoryType,
    boolean required,
    boolean requiresVerification,
    boolean requiresExpiryDate,
    String allowedFileTypes,
    long maximumFileSize,
    boolean active,
    boolean sensitive,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
