package com.hrmspro.modules.department.dto;

import com.hrmspro.modules.department.domain.DepartmentStatus;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DepartmentResponse(
    UUID id,
    String departmentName,
    String departmentCode,
    String description,
    DepartmentHeadSummary departmentHead,
    long employeeCount,
    DepartmentStatus status,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
