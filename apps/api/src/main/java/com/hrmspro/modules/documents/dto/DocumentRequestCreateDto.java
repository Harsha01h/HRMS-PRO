package com.hrmspro.modules.documents.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record DocumentRequestCreateDto(
    @NotNull UUID employeeId,
    @NotNull UUID documentCategoryId,
    @NotBlank @Size(max = 180) String title,
    @NotBlank @Size(max = 1000) String instructions,
    @NotNull LocalDate dueDate
) {
}
