package com.hrmspro.modules.department.dto;

import com.hrmspro.modules.department.domain.DepartmentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateDepartmentRequest(
    @NotBlank(message = "Department name is required.")
    @Size(min = 2, max = 120, message = "Department name must be between 2 and 120 characters.")
    String departmentName,

    @NotBlank(message = "Department code is required.")
    @Size(min = 2, max = 32, message = "Department code must be between 2 and 32 characters.")
    @Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message = "Department code may contain only letters, numbers, hyphens, and underscores."
    )
    String departmentCode,

    @Size(max = 500, message = "Description must not exceed 500 characters.")
    String description,

    UUID departmentHeadId,

    @NotNull(message = "Department status is required.")
    DepartmentStatus status
) {
}
