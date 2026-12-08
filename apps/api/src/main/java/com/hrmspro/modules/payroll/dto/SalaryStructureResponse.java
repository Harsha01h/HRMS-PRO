package com.hrmspro.modules.payroll.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SalaryStructureResponse(
    UUID id,
    String code,
    String name,
    String description,
    boolean active,
    String createdByEmail,
    List<SalaryStructureComponentResponse> components,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
