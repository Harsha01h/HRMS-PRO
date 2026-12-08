package com.hrmspro.modules.documents.dto;

import com.hrmspro.modules.documents.domain.DocumentVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record DocumentUpdateRequest(
    @NotBlank @Size(max = 180) String title,
    @Size(max = 1000) String description,
    LocalDate issueDate,
    LocalDate expiryDate,
    DocumentVisibility visibility,
    UUID departmentId,
    Boolean requiresAcknowledgment,
    Boolean legalHold
) {
}
