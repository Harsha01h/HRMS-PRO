package com.hrmspro.modules.documents.dto;

import com.hrmspro.modules.documents.domain.CategoryType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DocumentCategoryRequest(
    @NotBlank @Size(max = 120) String name,
    @NotBlank @Size(max = 64) String code,
    @Size(max = 600) String description,
    @NotNull CategoryType categoryType,
    boolean required,
    boolean requiresVerification,
    boolean requiresExpiryDate,
    @NotBlank @Size(max = 120) String allowedFileTypes,
    @NotNull @Min(1024) @Max(10485760) Long maximumFileSize,
    boolean active,
    boolean sensitive
) {
}
