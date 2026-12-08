package com.hrmspro.modules.helpdesk.dto;

import com.hrmspro.modules.helpdesk.domain.ConfidentialityLevel;
import com.hrmspro.modules.helpdesk.domain.TicketPriority;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TicketCategoryResponse(
    UUID id,
    String name,
    String code,
    String description,
    TicketPriority defaultPriority,
    UUID assignedDepartmentId,
    String assignedDepartmentName,
    UUID defaultSupportGroupId,
    String defaultSupportGroupName,
    UUID slaPolicyId,
    String slaPolicyName,
    ConfidentialityLevel confidentialityLevel,
    boolean active,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
}
